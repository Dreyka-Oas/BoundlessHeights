package oas.dreyka.boundlesscosmos.cube.height;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import oas.dreyka.boundlesscosmos.cube.scan.HeightScan;

/** Answers for the heights of the normal game only, whatever was built above. */
public final class NormalRange {
    private NormalRange() {
    }

    /** @param found the highest block the height map knows, cubes included */
    public static int highest(LevelChunk chunk, Heightmap.Types type, BlockPos found) {
        int top = CubeColumn.of(chunk).world().maxY();
        return found.getY() <= top ? found.getY() : HeightScan.highest(chunk, found.atY(top), type.isOpaque());
    }
}
