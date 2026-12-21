package oas.dreyka.boundlessheights.planet;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import oas.dreyka.boundlessheights.cube.pos.WidePos;

/**
 * The planet the world itself is.
 *
 * @param rock what lies under the normal range, or null for the void
 * @param half blocks from its center to each side and to its bottom, a multiple of 16; 0 = it never ends, {@link #NOWHERE} = there is none
 */
public record HomePlanet(BlockState rock, int half) {
    /** A side that no block is inside of: the world is empty space. */
    public static final int NOWHERE = -16;

    public boolean isEndless() {
        return half == 0;
    }

    public int bottom() {
        return isEndless() ? -WidePos.LIMIT : -half;
    }

    public boolean hasChunk(int chunkX, int chunkZ) {
        return isEndless() || isWithin(SectionPos.sectionToBlockCoord(chunkX)) && isWithin(SectionPos.sectionToBlockCoord(chunkZ));
    }

    public boolean hasBlock(int x, int y, int z) {
        return isEndless() || isWithin(x) && isWithin(y) && isWithin(z);
    }

    private boolean isWithin(int block) {
        return block >= -half && block < half;
    }
}
