package oas.dreyka.boundlessheights.server;

import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ServerLevelData;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.cube.ChunkPlace;
import oas.dreyka.boundlessheights.cube.ColumnScan;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.CubeContents;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import oas.dreyka.boundlessheights.gen.DeepGenerator;
import oas.dreyka.boundlessheights.light.CubeArrivals;
import oas.dreyka.boundlessheights.planet.BoundedGenerator;
import oas.dreyka.boundlessheights.planet.HomePlanet;
import oas.dreyka.boundlessheights.planet.HomeSize;
import oas.dreyka.boundlessheights.storage.CubeData;
import oas.dreyka.boundlessheights.storage.CubeLoader;
import oas.dreyka.boundlessheights.storage.CubeStore;

/**
 * Keeps the cubes of one world: puts them in place, ticks, saves and drops them.
 *
 * <p>Everything here runs on the world thread. {@link CubeLoader} brings the cubes, {@link CubeSender} shows them.
 */
public final class ServerCubes extends LevelCubes {
    private static final int SWEEP_TICKS = 20;
    private static final int INSTALLS_PER_TICK = 96;

    private final ServerLevel level;
    private final Viewers viewers = new Viewers(this);
    private final CubeSender sender;
    private final Long2ObjectOpenHashMap<CubeColumn> active = new Long2ObjectOpenHashMap<>();
    private final Map<CubeColumn, List<Cube>> waitingForLight = new LinkedHashMap<>();
    /** Only in the main world of a dedicated server. */
    private WidthRules widths;
    private DeepGenerator generator;
    private CubeStore store;
    private CubeLoader loader;

    public ServerCubes(ServerLevel level) {
        super(level);
        this.level = level;
        this.sender = new CubeSender(level, viewers);
    }

    /** Called once the world is fully built. */
    public void open(Path folder, String worldName) {
        Path own = folder.resolve("boundlessheights");
        generator = DeepGenerator.forLevel(level);
        boolean isPlanet = level.dimension() == Level.OVERWORLD && level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator;
        boolean isNew = !((ServerLevelData) level.getLevelData()).isInitialized();
        int half = isPlanet ? HomeSize.of(own, isNew, Settings.homeHalf()) : 0;
        boolean hasRock = generator != null && half != HomePlanet.NOWHERE;
        ground().setHome(new HomePlanet(hasRock ? generator.rock() : null, half));
        ground().setSky(Settings.sky());
        ((BoundedGenerator) level.getChunkSource().getGenerator()).boundlessheights$setGround(ground());
        store = new CubeStore(level, worldName, own);
        loader = new CubeLoader(level, ground(), generator, store);
        widths = level.dimension() == Level.OVERWORLD && server().isDedicatedServer() ? new WidthRules() : null;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    ServerLevel serverLevel() {
        return level;
    }

    MinecraftServer server() {
        return level.getServer();
    }

    // Loading

    @Override
    protected LevelChunkSection load(CubeColumn column, int sectionY) {
        CubeData data = loader == null ? null : loader.load(column, sectionY);
        if (data == null) {
            return null;
        }
        data.cube().keepUntil(level.getGameTime() + Settings.keepTicks());
        install(column, data);
        return data.cube().section();
    }

    private void installReady() {
        for (int i = 0; i < INSTALLS_PER_TICK; i++) {
            CubeLoader.Ready next = loader.next();
            if (next == null) {
                return;
            }
            CubeColumn column = next.column();
            ChunkPos pos = column.chunk().getPos();
            if (column.peek(next.y()) != null || level.getChunkSource().getChunkNow(ChunkPlace.x(pos), ChunkPlace.z(pos)) != column.chunk()) {
                continue;
            }
            if (next.data() != null) {
                install(column, next.data());
            } else {
                column.forgetStored(next.y());
            }
        }
    }

    private void install(CubeColumn column, CubeData data) {
        Cube cube = data.cube();
        ChunkPos chunk = column.chunk().getPos();
        column.put(cube);
        active.put(ChunkPlace.key(chunk), column);
        SectionPos pos = SectionPos.of(chunk, cube.y());
        IntList changedSky = ColumnScan.include(column, cube);
        if (!changedSky.isEmpty()) {
            sender.heightsChanged(column);
        }
        data.restoreInto(level, column.chunk());
        level.getPoiManager().checkConsistencyWithBlocks(pos, cube.section());
        if (cube.section().hasOnlyAir()) {
            cube.setLit();
        } else {
            ((CubeArrivals) level.getLightEngine()).boundlessheights$cubeLoaded(pos, cube.section());
            waitingForLight.computeIfAbsent(column, key -> new ArrayList<>()).add(cube);
        }
        int[] sky = column.sky();
        for (int index : changedSky) {
            checkLight(chunk, index, sky[index] == Integer.MIN_VALUE ? pos.minBlockY() : sky[index]);
        }
    }

    private void checkLight(ChunkPos chunk, int index, int y) {
        level.getLightEngine().checkBlock(SectionPos.of(chunk, 0).origin().offset(index & 15, y, index >> 4));
    }

    public void onLoaded(LevelChunk chunk) {
        CubeColumn column = CubeColumn.of(chunk);
        boolean hasCubes = !column.stored().isEmpty();
        lightPlanets(chunk, column);
        if (!hasCubes && store != null) {
            findAgain(chunk, column);
        }
    }

    /** The plain game saved this chunk since, so the chunk file says nothing of its cubes: they set sky and heights right as they load. */
    private void findAgain(LevelChunk chunk, CubeColumn column) {
        for (int sectionY : store.readList(chunk.getPos())) {
            column.addStored(sectionY);
            loader.request(column, sectionY);
        }
    }

    /** The game lit a new chunk down to the ground of the world, through the planets above it. */
    private void lightPlanets(LevelChunk chunk, CubeColumn column) {
        ChunkPos pos = chunk.getPos();
        if (column.sky() != null || !ground().hasPlanets(ChunkPlace.x(pos), ChunkPlace.z(pos))) {
            return;
        }
        column.widen();
        sender.heightsChanged(column);
        int[] sky = column.sky();
        for (int index = 0; index < sky.length; index++) {
            if (sky[index] != Integer.MIN_VALUE) {
                checkLight(pos, index, sky[index]);
            }
        }
    }

    @Override
    protected Cube create(CubeColumn column, int sectionY) {
        Cube cube = super.create(column, sectionY);
        active.put(ChunkPlace.key(column.chunk().getPos()), column);
        sender.heightsChanged(column);
        return cube;
    }

    @Override
    public void onChanged(CubeColumn column, Cube cube, BlockPos pos) {
        cube.setUnsaved(true);
        cube.keepUntil(level.getGameTime() + Settings.keepTicks());
        column.addStored(cube.y());
    }

    // Saving and unloading

    private void save(CubeColumn column, Cube cube) {
        if (!cube.isUnsaved() && !hasLivingContent(column, cube)) {
            return;
        }
        ChunkPos pos = column.chunk().getPos();
        store.write(ChunkPlace.x(pos), cube.y(), ChunkPlace.z(pos), CubeData.write(level, column.chunk(), cube));
        cube.setUnsaved(false);
        if (!column.isListed()) {
            store.writeList(pos, column.stored().toIntArray());
            column.setListed();
        }
    }

    /** Chests, furnaces and planned ticks change without any block changing. */
    private static boolean hasLivingContent(CubeColumn column, Cube cube) {
        return column.stored().contains(cube.y())
            && (column.chunk().getBlockTicks().count() > 0 || column.chunk().getFluidTicks().count() > 0
                || !CubeContents.blockEntitiesIn(column.chunk(), cube.y()).isEmpty());
    }

    private void unload(CubeColumn column, Cube cube) {
        save(column, cube);
        SectionPos pos = SectionPos.of(column.chunk().getPos(), cube.y());
        CubeContents.removeFrom(column.chunk(), cube.y());
        column.remove(cube.y());
        ((PoiSections<?>) level.getPoiManager()).boundlessheights$forget(pos.asLong());
        level.getLightEngine().updateSectionStatus(pos, true);
        sender.forget(pos);
    }

    /** The whole chunk leaves memory. */
    public void unloadColumn(LevelChunk chunk) {
        CubeColumn column = active.remove(ChunkPlace.key(chunk.getPos()));
        if (column != null) {
            for (Cube cube : List.copyOf(column.cubes())) {
                unload(column, cube);
            }
            waitingForLight.remove(column);
            sender.forget(column);
        }
    }

    public void saveAll(boolean flush) {
        for (CubeColumn column : active.values()) {
            for (Cube cube : column.cubes()) {
                save(column, cube);
            }
        }
        if (flush && store != null) {
            store.flush();
        }
    }

    public void close() {
        if (store != null) {
            store.close();
        }
    }

    private void sweep() {
        long now = level.getGameTime();
        int turn = (int) Math.floorMod(now, (long) SWEEP_TICKS);
        List<CubeColumn> emptied = new ArrayList<>();
        for (Long2ObjectMap.Entry<CubeColumn> entry : active.long2ObjectEntrySet()) {
            if (Math.floorMod(Long.hashCode(entry.getLongKey() * 0x9E3779B97F4A7C15L), SWEEP_TICKS) != turn) {
                continue;
            }
            CubeColumn column = entry.getValue();
            ChunkPos pos = column.chunk().getPos();
            for (Cube cube : List.copyOf(column.cubes())) {
                if (cube.keepUntil() < now && !viewers.isNear(ChunkPlace.x(pos), cube.y(), ChunkPlace.z(pos))) {
                    unload(column, cube);
                }
            }
            if (column.isEmpty()) {
                emptied.add(column);
            }
        }
        for (CubeColumn column : emptied) {
            active.remove(ChunkPlace.key(column.chunk().getPos()));
        }
        if (turn == 0) {
            viewers.prune();
            sender.prune();
        }
    }

    // Ticking

    public void tick() {
        if (widths != null) {
            widths.apply(level.getServer().getPlayerList());
        }
        viewers.update();
        installReady();
        sweep();
        waitingForLight.forEach((column, cubes) -> {
            ChunkPos pos = column.chunk().getPos();
            Game.afterLight(level, ChunkPlace.x(pos), ChunkPlace.z(pos), () -> cubes.forEach(Cube::setLit));
        });
        waitingForLight.clear();
        sender.sendChanges();
    }

    /** Grass, crops, leaves and lava of the cubes, with the same odds as in normal sections. */
    public void randomTicks(LevelChunk chunk, int speed) {
        CubeColumn column = CubeColumn.of(chunk);
        if (column.isEmpty()) {
            return;
        }
        RandomSource random = level.getRandom();
        for (Cube cube : column.cubes()) {
            LevelChunkSection section = cube.section();
            if (!section.isRandomlyTicking() || isPaused(ChunkPlace.x(chunk.getPos()), cube.y(), ChunkPlace.z(chunk.getPos()))) {
                continue;
            }
            BlockPos origin = SectionPos.of(chunk.getPos(), cube.y()).origin();
            for (int i = 0; i < speed; i++) {
                int bits = random.nextInt();
                int x = bits & 15;
                int y = bits >> 8 & 15;
                int z = bits >> 16 & 15;
                BlockState state = section.getBlockState(x, y, z);
                FluidState fluid = state.getFluidState();
                if (state.isRandomlyTicking()) {
                    state.randomTick(level, origin.offset(x, y, z), random);
                }
                if (fluid.isRandomlyTicking()) {
                    fluid.randomTick(level, origin.offset(x, y, z), random);
                }
            }
        }
    }

    /** Creatures and objects high above or far below everyone wait, instead of keeping cubes loaded for nothing. */
    public boolean mayTick(Entity entity) {
        if (entity instanceof ServerPlayer || !isOutsideBlock(entity.getBlockY())) {
            return true;
        }
        SectionPos pos = SectionPos.of(entity);
        return entity.hasExactlyOnePlayerPassenger() || viewers.livesAt(pos.x(), pos.y(), pos.z(), simulationHeight());
    }

    private int simulationHeight() {
        return Settings.simulationHeight(server().getPlayerList().getSimulationDistance());
    }

    /**
     * Nothing grows, flows or runs in a cube that players see without being close enough in height. A chunk kept loaded
     * on purpose, with a command or by another mod, lives whole.
     */
    private boolean isPaused(int x, int y, int z) {
        int height = simulationHeight();
        return height < Settings.viewHeight(server().getPlayerList().getViewDistance())
            && viewers.isNear(x, y, z) && !viewers.livesAt(x, y, z, height) && !Game.isForced(level, ChunkPlace.key(x, z));
    }

    public boolean isPaused(BlockPos pos) {
        return isOutsideBlock(pos.getY())
            && isPaused(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getY()), SectionPos.blockToSectionCoord(pos.getZ()));
    }

    /** How far above or below a player things are still shown. */
    public int verticalSight() {
        return Math.max(level.getHeight(), (Settings.viewHeight(server().getPlayerList().getViewDistance()) + PlayerView.MARGIN) * 16);
    }

    // Sending

    /** Starts loading a cube in the background. Returns false when there is nothing to load there. */
    boolean request(CubeColumn column, int sectionY) {
        return loader.request(column, sectionY);
    }

    CubeSender sender() {
        return sender;
    }

    public void forgetColumn(ServerPlayer player, ChunkPos chunk) {
        viewers.forgetColumn(player, chunk);
    }

    /** Returns true when the change is in a cube, so the game's own code must not handle it. */
    public boolean blockChanged(BlockPos pos) {
        if (!isOutsideBlock(pos.getY())) {
            return false;
        }
        sender.blockChanged(pos);
        return true;
    }

    public void lightChanged(SectionPos pos) {
        if (isOutside(pos.y())) {
            sender.lightChanged(pos);
        }
    }

    /** The void starts below the lowest planet and the lowest cube around, or nowhere when the ground never ends. */
    @Override
    public int voidHeight(int chunkX, int chunkZ) {
        if (generator != null) {
            return ground().lowest();
        }
        int lowest = SectionPos.blockToSectionCoord(ground().lowest());
        for (int z = -1; z <= 1; z++) {
            for (int x = -1; x <= 1; x++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX + x, chunkZ + z);
                if (chunk != null) {
                    for (int y : CubeColumn.of(chunk).stored()) {
                        lowest = Math.min(lowest, y);
                    }
                }
            }
        }
        return SectionPos.sectionToBlockCoord(lowest);
    }
}
