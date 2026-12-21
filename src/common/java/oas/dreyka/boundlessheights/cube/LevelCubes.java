package oas.dreyka.boundlessheights.cube;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.planet.WorldGround;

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
    private final WorldGround ground;

    public LevelCubes(Level level) {
        this.level = level;
        this.minSection = Game.minY(level) >> 4;
        this.nothing = Game.emptySection(level);
        this.maxSection = Game.minY(level) + level.getHeight() - 1 >> 4;
        this.ground = new WorldGround(level, minSection);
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

    /** Last block height of the normal range. */
    public int maxY() {
        return SectionPos.sectionToBlockCoord(maxSection, 15);
    }

    public boolean isOutside(int sectionY) {
        return sectionY < minSection || sectionY > maxSection;
    }

    public boolean isOutsideBlock(int y) {
        return isOutside(SectionPos.blockToSectionCoord(y));
    }

    /** Where there is ground nobody visited yet: the world's own planet and those of other mods. */
    public WorldGround ground() {
        return ground;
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

    /** The lowest planet, or the lowest cube known in the chunk and its eight neighbours when that one is lower. */
    protected int lowestAround(int chunkX, int chunkZ) {
        int lowest = SectionPos.blockToSectionCoord(ground.lowest());
        for (int z = -1; z <= 1; z++) {
            for (int x = -1; x <= 1; x++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX + x, chunkZ + z);
                lowest = chunk == null ? lowest : CubeColumn.of(chunk).stored().lowest(lowest);
            }
        }
        return SectionPos.sectionToBlockCoord(lowest);
    }
}
