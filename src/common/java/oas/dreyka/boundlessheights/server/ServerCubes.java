package oas.dreyka.boundlessheights.server;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.storage.ServerLevelData;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.cube.ChunkPlace;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.CubeContents;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import oas.dreyka.boundlessheights.gen.DeepGenerator;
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

    private final ServerLevel level;
    private final Viewers viewers = new Viewers(this);
    private final CubeSender sender;
    private final Long2ObjectOpenHashMap<CubeColumn> active = new Long2ObjectOpenHashMap<>();
    private final CubeInstaller installer;
    private final CubeLife life;
    /** Only in the main world of a dedicated server. */
    private WidthRules widths;
    private DeepGenerator generator;
    private CubeStore store;
    private CubeLoader loader;

    public ServerCubes(ServerLevel level) {
        super(level);
        this.level = level;
        this.sender = new CubeSender(level, viewers);
        this.installer = new CubeInstaller(level, ground(), sender, active);
        this.life = new CubeLife(level, this, viewers);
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
        installer.install(column, data);
        return data.cube().section();
    }

    public void onLoaded(LevelChunk chunk) {
        CubeColumn column = CubeColumn.of(chunk);
        boolean hasCubes = !column.stored().isEmpty();
        installer.lightPlanets(chunk, column);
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
            installer.forget(column);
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
        installer.installReady(loader);
        sweep();
        installer.followLight();
        sender.sendChanges();
    }

    // Sending

    /** Starts loading a cube in the background. Returns false when there is nothing to load there. */
    boolean request(CubeColumn column, int sectionY) {
        return loader.request(column, sectionY);
    }

    public CubeLife life() {
        return life;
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
