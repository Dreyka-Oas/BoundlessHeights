package oas.dreyka.boundlessheights.cube.scan;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunkSection;
import oas.dreyka.boundlessheights.cube.CubeColumn;

/** What the two scans of a column share: how to jump over the empty stretches between its cubes. */
final class ColumnScan {
    static final int NOTHING = Integer.MIN_VALUE;

    private ColumnScan() {
    }

    /** Ground nobody visited yet, taken for solid. */
    static boolean isUnvisitedRock(CubeColumn column, int sectionY, LevelChunkSection section) {
        return section == null && !column.stateOfMissing(sectionY).isAir();
    }

    static boolean isEmpty(LevelChunkSection section) {
        return section == null || section.hasOnlyAir();
    }

    /** Height right above the next section that may hold blocks, under an empty one; {@link #NOTHING} when there is none. */
    static int topOfNext(CubeColumn column, int sectionY, LevelChunkSection empty) {
        int next = empty == null ? column.nextSectionBelow(sectionY, NOTHING) : sectionY - 1;
        return next == NOTHING ? NOTHING : SectionPos.sectionToBlockCoord(next + 1);
    }
}
