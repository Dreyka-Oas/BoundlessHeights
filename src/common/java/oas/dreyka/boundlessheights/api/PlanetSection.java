package oas.dreyka.boundlessheights.api;

import java.util.SplittableRandom;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** A section (16 blocks on each axis) of a planet being made. Positions are those of the world. */
public final class PlanetSection {
    private final LevelChunkSection blocks;
    private final int x;
    private final int y;
    private final int z;
    private final long seed;
    private final SplittableRandom random;

    /** Made by Boundless Heights. */
    public PlanetSection(LevelChunkSection blocks, int x, int y, int z, long seed, SplittableRandom random) {
        this.blocks = blocks;
        this.x = x;
        this.y = y;
        this.z = z;
        this.seed = seed;
        this.random = random;
    }

    /** Lowest block on each axis; the section goes up to 15 blocks further. */
    public int minX() {
        return x;
    }

    public int minY() {
        return y;
    }

    public int minZ() {
        return z;
    }

    /** Seed of the world, for noise that goes on from one section to the next. */
    public long seed() {
        return seed;
    }

    /** Luck of this section alone: always the same numbers for the same section of the same world. */
    public SplittableRandom random() {
        return random;
    }

    /** Puts a block. Chests and other blocks holding data start empty; positions outside the section are refused. */
    public void set(int blockX, int blockY, int blockZ, BlockState state) {
        if (blockX >> 4 != x >> 4 || blockY >> 4 != y >> 4 || blockZ >> 4 != z >> 4) {
            throw new IllegalArgumentException("Block " + blockX + " " + blockY + " " + blockZ + " is outside the section at " + x + " " + y + " " + z);
        }
        blocks.setBlockState(blockX & 15, blockY & 15, blockZ & 15, state, false);
    }
}
