package oas.dreyka.boundlessheights.light.sky;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import oas.dreyka.boundlessheights.cube.CubeColumn;

/** Added to the sky map of a chunk: from then on it answers with the heights kept by the cubes. Null = back to normal. */
public interface WideSky {
    void boundlessheights$follow(CubeColumn column);

    /** Lowest block lit by the open sky, for x + z * 16; null in a chunk without cubes. */
    int[] boundlessheights$edges();

    /** The sky edges of the chunk of that column, or null when it is not loaded or has no cubes. */
    static int[] edgesAt(LightChunkGetter chunks, long zeroNode) {
        LightChunk chunk = chunks.getChunkForLighting(SectionPos.x(zeroNode), SectionPos.z(zeroNode));
        return chunk == null ? null : ((WideSky) chunk.getSkyLightSources()).boundlessheights$edges();
    }

    /** The lowest block lit by the open sky of each of the 256 columns of the game's map, never under the given floor. */
    static int[] edgesOf(ChunkSkyLightSources sources, int floor) {
        int[] edges = new int[256];
        for (int i = 0; i < 256; i++) {
            edges[i] = Math.max(floor, sources.getLowestSourceY(i & 15, i >> 4));
        }
        return edges;
    }
}
