package oas.dreyka.boundlessheights.cube.height;

import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.scan.HeightScan;

/** Answers for the heights of the normal game only, whatever was built above. */
public final class NormalRange {
    private NormalRange() {
    }

    /** @param height what the height map says, cubes included */
    public static int highest(LevelChunk chunk, Heightmap.Types type, int x, int z, int height) {
        int top = CubeColumn.of(chunk).world().maxY();
        return height <= top ? height : HeightScan.highest(chunk, x, z, top, type.isOpaque());
    }
}
