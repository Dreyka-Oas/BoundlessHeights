package oas.dreyka.boundlessheights.server;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.server.view.CubeSender;
import oas.dreyka.boundlessheights.server.view.Viewers;

/**
 * Keeps the cubes of one world: puts them in place, ticks, saves and drops them.
 *
 * <p>Everything here runs on the world thread. {@link OpenedWorld} loads and keeps the cubes, {@link CubeSender} shows them.
 */
public final class ServerCubes extends LevelCubes {
    private final ServerLevel level;
    private final Viewers viewers = new Viewers(this);
    private final CubeSender sender;
    private final Long2ObjectOpenHashMap<CubeColumn> active = new Long2ObjectOpenHashMap<>();
    private final CubeInstaller installer;
    private final CubeLife life;
    /** Null until the world is fully built. */
    private OpenedWorld opened;

    public ServerCubes(ServerLevel level) {
        super(level);
        this.level = level;
        this.sender = new CubeSender(level, viewers);
        this.installer = new CubeInstaller(level, ground(), sender, active);
        this.life = new CubeLife(level, this, viewers);
    }

    /** Called once the world is fully built. */
    public void open(Path folder, String worldName) {
        opened = OpenedWorld.open(this, folder, worldName, active);
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    public ServerLevel serverLevel() {
        return level;
    }

    @Override
    protected LevelChunkSection load(CubeColumn column, int sectionY) {
        return opened == null ? null : opened.install(column, sectionY, installer);
    }

    public void onLoaded(LevelChunk chunk) {
        CubeColumn column = CubeColumn.of(chunk);
        boolean hasCubes = !column.stored().isEmpty();
        installer.lightPlanets(chunk, column);
        if (!hasCubes && opened != null) {
            opened.findAgain(chunk, column);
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
        column.stored().add(cube.y());
    }

    /** The whole chunk leaves memory. */
    public void unloadColumn(LevelChunk chunk) {
        if (opened != null) {
            opened.keeper().unloadColumn(chunk);
        }
    }

    public void saveAll(boolean flush) {
        if (opened != null) {
            opened.keeper().saveAll(flush);
        }
    }

    public void close() {
        if (opened != null) {
            opened.store().close();
        }
    }

    public void tick() {
        opened.tick(this);
    }

    /** Starts loading a cube in the background. Returns false when there is nothing to load there. */
    public boolean request(CubeColumn column, int sectionY) {
        return opened.loader().request(column, sectionY);
    }

    public CubeLife life() {
        return life;
    }

    public CubeSender sender() {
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
        sender.light().changed(pos);
    }

    /** The void starts below the lowest planet and the lowest cube around, or nowhere when the ground never ends. */
    @Override
    public int voidHeight(int chunkX, int chunkZ) {
        return opened != null && opened.generator() != null ? ground().lowest() : lowestAround(chunkX, chunkZ);
    }
}
