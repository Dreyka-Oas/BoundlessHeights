package oas.dreyka.boundlessheights.cube;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import oas.dreyka.boundlessheights.compat.Game;

/**
 * What one world knows about its cubes. This base version is a world without cubes, as on a server without the mod;
 * the server and the client each have their own.
 */
public class LevelCubes {
    protected final Level level;
    private final int minSection;
    private final int maxSection;
    private final Thread owner = Thread.currentThread();
    private final LevelChunkSection nothing;
    private volatile BlockState floor;

    public LevelCubes(Level level) {
        this.level = level;
        this.minSection = Game.minY(level) >> 4;
        this.nothing = Game.emptySection(level);
        this.maxSection = Game.minY(level) + level.getHeight() - 1 >> 4;
    }

    public Level level() {
        return level;
    }

    public boolean isEnabled() {
        return false;
    }

    /** First and last section of the game's own height range. */
    public int minSection() {
        return minSection;
    }

    public int maxSection() {
        return maxSection;
    }

    public boolean isOutside(int sectionY) {
        return sectionY < minSection || sectionY > maxSection;
    }

    public boolean isOutsideBlock(int y) {
        return isOutside(SectionPos.blockToSectionCoord(y));
    }

    /** Block filling the ground that is not loaded yet under the normal range, or null where there is only void. */
    public BlockState floor() {
        return floor;
    }

    public void setFloor(BlockState state) {
        floor = state;
    }

    public boolean isOwnThread() {
        return Thread.currentThread() == owner;
    }

    /** Loads a missing cube at once when it has something to show, on the world's own thread only. */
    protected LevelChunkSection load(CubeColumn column, int sectionY) {
        return null;
    }

    /** Called when a block is placed where no cube exists yet. */
    protected Cube create(CubeColumn column, int sectionY) {
        Cube cube = new Cube(sectionY, Game.emptySection(level));
        cube.setLit();
        column.put(cube);
        return cube;
    }

    /** Shared section for writes that change nothing, such as putting air where there is no cube. Never written to. */
    public LevelChunkSection nothing() {
        return nothing;
    }

    /** Called after any block change inside a cube. */
    public void onChanged(CubeColumn column, Cube cube, BlockPos pos) {
    }

    /** Called when all the cubes of a chunk are about to be forgotten at once. */
    public void onCleared(CubeColumn column) {
    }

    /** Lowest height something can fall to before the void takes it. */
    public int voidHeight(int chunkX, int chunkZ) {
        return Game.minY(level);
    }
}
