package oas.dreyka.boundlesscosmos.cube.height;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import oas.dreyka.boundlesscosmos.cube.pos.ChunkPlace;

/**
 * Heights of the sections in use, per chunk, lowest first. An array is replaced, never edited, so a visitor may add or
 * remove sections while going through one. One thread only.
 */
public final class SectionColumns {
    private static final int[] EMPTY = {};

    private final Long2ObjectOpenHashMap<int[]> columns = new Long2ObjectOpenHashMap<>();

    /** Chunks from one corner to the other, both included. */
    public record Area(int minX, int minZ, int maxX, int maxZ) {
        private long size() {
            return (maxX - (long) minX + 1) * (maxZ - (long) minZ + 1);
        }

        private boolean contains(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    /** Gets the heights of one chunk; answers false to stop the visit. */
    public interface Visitor {
        boolean visit(int x, int z, int[] heights);
    }

    public void add(int x, int y, int z) {
        columns.put(ChunkPlace.key(x, z), SortedHeights.with(heights(x, z), y));
    }

    public void remove(int x, int y, int z) {
        int[] next = SortedHeights.without(heights(x, z), y);
        if (next.length == 0) {
            columns.remove(ChunkPlace.key(x, z));
        } else {
            columns.put(ChunkPlace.key(x, z), next);
        }
    }

    public int[] heights(int x, int z) {
        return columns.getOrDefault(ChunkPlace.key(x, z), EMPTY);
    }

    /** Visits the chunks of an area, or all known chunks when that is shorter. */
    public void visit(Area area, Visitor visitor) {
        if (area.size() > columns.size()) {
            for (long key : columns.keySet().toLongArray()) {
                int x = (int) key;
                int z = (int) (key >> 32);
                if (area.contains(x, z) && !visitor.visit(x, z, heights(x, z))) {
                    return;
                }
            }
            return;
        }
        for (int x = area.minX(); x <= area.maxX(); x++) {
            for (int z = area.minZ(); z <= area.maxZ(); z++) {
                int[] heights = heights(x, z);
                if (heights.length > 0 && !visitor.visit(x, z, heights)) {
                    return;
                }
            }
        }
    }
}
