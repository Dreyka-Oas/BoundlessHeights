package oas.dreyka.boundlessheights.light;

import net.minecraft.world.level.chunk.DataLayer;

/** Sky light of a section nobody lit yet, in a chunk with cubes. */
public final class NewLayer {
    private NewLayer() {
    }

    /** Full over the edge of the open sky, under it what comes from the next layer above, which may be null. */
    public static DataLayer under(int[] edges, int bottom, DataLayer above, int aboveBottom) {
        int highest = Integer.MIN_VALUE;
        for (int edge : edges) {
            highest = Math.max(highest, edge);
        }
        if (highest <= bottom) {
            return new DataLayer(15);
        }
        DataLayer layer = new DataLayer();
        for (int index = 0; index < edges.length; index++) {
            int x = index & 15;
            int z = index >> 4;
            int under = above == null || aboveBottom >= edges[index] ? 0 : above.get(x, 0, z);
            for (int y = 0; y < 16; y++) {
                int level = bottom + y >= edges[index] ? 15 : under;
                if (level > 0) {
                    layer.set(x, y, z, level);
                }
            }
        }
        return layer;
    }
}
