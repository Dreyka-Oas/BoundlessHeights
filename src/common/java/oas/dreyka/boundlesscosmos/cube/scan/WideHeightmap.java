package oas.dreyka.boundlesscosmos.cube.scan;

import java.util.Map;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;

/** Added to the game's height maps: heights that do not fit in their few bits, or null while the game's are enough. */
public interface WideHeightmap {
    int[] boundlesscosmos$wide();

    /** The cubes of the full chunk these heights belong to. */
    CubeColumn boundlesscosmos$column();

    void boundlesscosmos$setWide(int[] heights);

    boolean boundlesscosmos$isOpaque(BlockState state);

    static void widenAll(LevelChunk chunk) {
        for (Map.Entry<Heightmap.Types, Heightmap> entry : chunk.getHeightmaps()) {
            int[] heights = new int[256];
            for (int i = 0; i < 256; i++) {
                heights[i] = entry.getValue().getFirstAvailable(i & 15, i >> 4);
            }
            ((WideHeightmap) entry.getValue()).boundlesscosmos$setWide(heights);
        }
    }

    /** Hands each of the chunk's height maps back to the game's own heights. */
    static void narrowAll(LevelChunk chunk) {
        for (Map.Entry<Heightmap.Types, Heightmap> entry : chunk.getHeightmaps()) {
            ((WideHeightmap) entry.getValue()).boundlesscosmos$setWide(null);
        }
    }
}
