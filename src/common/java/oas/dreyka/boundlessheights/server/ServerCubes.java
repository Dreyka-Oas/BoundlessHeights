package oas.dreyka.boundlessheights.server;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.nio.file.Path;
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
    private CubeKeeper keeper;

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
        keeper = new CubeKeeper(this, store, active);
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

    /** The whole chunk leaves memory. */
    public void unloadColumn(LevelChunk chunk) {
        if (keeper != null) {
            keeper.unloadColumn(chunk);
        }
    }

    public void saveAll(boolean flush) {
        if (keeper != null) {
            keeper.saveAll(flush);
        }
    }

    public void close() {
        if (store != null) {
            store.close();
        }
    }

    // Ticking

    public void tick() {
        if (widths != null) {
            widths.apply(level.getServer().getPlayerList());
        }
        viewers.update();
        installer.installReady(loader);
        keeper.sweep();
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

    CubeInstaller installer() {
        return installer;
    }

    Viewers viewers() {
        return viewers;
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
            sender.light().changed(pos);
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
                lowest = chunk == null ? lowest : CubeColumn.of(chunk).lowestStored(lowest);
            }
        }
        return SectionPos.sectionToBlockCoord(lowest);
    }
}
