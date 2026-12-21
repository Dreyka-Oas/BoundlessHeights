package oas.dreyka.boundlessheights.light.sky;

import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import net.minecraft.world.level.lighting.LightEngine;

/** Lowest block lit by the open sky for each column of a chunk, with one more column on each side. */
public final class SkyEdges {
    private static final int SIZE = 18;

    private final int[] edges = new int[SIZE * SIZE];

    /** Gives the sky map of a chunk, or null when it is not there: the sky is then open all the way down. */
    public interface Sources {
        ChunkSkyLightSources of(int chunkX, int chunkZ);
    }

    public SkyEdges(Sources sources, int chunkX, int chunkZ) {
        for (int z = -1; z <= 16; z++) {
            for (int x = -1; x <= 16; x++) {
                ChunkSkyLightSources chunk = sources.of(chunkX + (x >> 4), chunkZ + (z >> 4));
                edges[index(x, z)] = chunk == null ? Integer.MIN_VALUE : chunk.getLowestSourceY(x & 15, z & 15);
            }
        }
    }

    private static int index(int x, int z) {
        return (z + 1) * SIZE + x + 1;
    }

    /** @param x from -1 to 16, as {@code z} */
    public int at(int x, int z) {
        return edges[index(x, z)];
    }

    /** Does the open sky light a block at this height or under it, here or right next to here? */
    public boolean reaches(int y) {
        for (int edge : edges) {
            if (edge <= y) {
                return true;
            }
        }
        return false;
    }

    /** What the light engine has to do for a block lit by the sky: spread it where it is darker, or 0 for nothing. */
    public long spreadFrom(int x, int y, int z) {
        int index = index(x, z);
        boolean down = y == edges[index];
        boolean north = y < edges[index - SIZE];
        boolean south = y < edges[index + SIZE];
        boolean west = y < edges[index - 1];
        boolean east = y < edges[index + 1];
        return down || north || south || west || east
            ? LightEngine.QueueEntry.increaseSkySourceInDirections(down, north, south, west, east)
            : 0;
    }
}
