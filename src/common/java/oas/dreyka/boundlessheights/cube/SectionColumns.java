package oas.dreyka.boundlessheights.cube;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;

/**
 * Heights of the sections in use, per chunk, lowest first. An array is replaced, never edited, so a visitor may add or
 * remove sections while going through one. One thread only.
 */
public final class SectionColumns {
    private static final int[] EMPTY = {};

    private final Long2ObjectOpenHashMap<int[]> columns = new Long2ObjectOpenHashMap<>();

    /** Gets the heights of one chunk; answers false to stop the visit. */
    public interface Visitor {
        boolean visit(int x, int z, int[] heights);
    }

    public void add(int x, int y, int z) {
        long key = ChunkPlace.key(x, z);
        int[] heights = heights(x, z);
        int place = Arrays.binarySearch(heights, y);
        if (place < 0) {
            int[] next = Arrays.copyOf(heights, heights.length + 1);
            System.arraycopy(heights, -place - 1, next, -place, heights.length + place + 1);
            next[-place - 1] = y;
            columns.put(key, next);
        }
    }

    public void remove(int x, int y, int z) {
        long key = ChunkPlace.key(x, z);
        int[] heights = heights(x, z);
        int place = Arrays.binarySearch(heights, y);
        if (place < 0) {
            return;
        }
        if (heights.length == 1) {
            columns.remove(key);
            return;
        }
        int[] next = Arrays.copyOf(heights, heights.length - 1);
        System.arraycopy(heights, place + 1, next, place, next.length - place);
        columns.put(key, next);
    }

    public int[] heights(int x, int z) {
        return columns.getOrDefault(ChunkPlace.key(x, z), EMPTY);
    }

    /** Visits the chunks of an area, or all known chunks when that is shorter. */
    public void visit(int minX, int minZ, int maxX, int maxZ, Visitor visitor) {
        if ((maxX - (long) minX + 1) * (maxZ - (long) minZ + 1) > columns.size()) {
            for (long key : columns.keySet().toLongArray()) {
                int x = (int) key;
                int z = (int) (key >> 32);
                if (x >= minX && x <= maxX && z >= minZ && z <= maxZ && !visitor.visit(x, z, heights(x, z))) {
                    return;
                }
            }
            return;
        }
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int[] heights = heights(x, z);
                if (heights.length > 0 && !visitor.visit(x, z, heights)) {
                    return;
                }
            }
        }
    }
}
