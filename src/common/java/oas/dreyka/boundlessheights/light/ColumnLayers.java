package oas.dreyka.boundlessheights.light;

import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Heights of the sections that hold sky light, per column, in order.
 *
 * <p>The game walks section by section through the gaps between them. That is fine for 24 sections, not between a house
 * at height 300 and one at height 300,000. Written by the light thread, read by any thread.
 */
public final class ColumnLayers {
    public static final int NONE_ABOVE = Integer.MAX_VALUE;
    public static final int NONE_BELOW = Integer.MIN_VALUE;
    private static final int[] EMPTY = {};

    private final ConcurrentHashMap<Long, int[]> columns = new ConcurrentHashMap<>();

    public void add(long column, int sectionY) {
        columns.merge(column, new int[] {sectionY}, (heights, added) -> {
            int place = Arrays.binarySearch(heights, added[0]);
            if (place >= 0) {
                return heights;
            }
            int[] next = Arrays.copyOf(heights, heights.length + 1);
            System.arraycopy(heights, -place - 1, next, -place, heights.length + place + 1);
            next[-place - 1] = added[0];
            return next;
        });
    }

    public void remove(long column, int sectionY) {
        columns.computeIfPresent(column, (key, heights) -> {
            int place = Arrays.binarySearch(heights, sectionY);
            if (place < 0) {
                return heights;
            }
            if (heights.length == 1) {
                return null;
            }
            int[] next = Arrays.copyOf(heights, heights.length - 1);
            System.arraycopy(heights, place + 1, next, place, next.length - place);
            return next;
        });
    }

    public int above(long column, int sectionY) {
        int[] heights = columns.getOrDefault(column, EMPTY);
        int place = Arrays.binarySearch(heights, sectionY);
        int next = place >= 0 ? place + 1 : -place - 1;
        return next < heights.length ? heights[next] : NONE_ABOVE;
    }

    public int below(long column, int sectionY) {
        int[] heights = columns.getOrDefault(column, EMPTY);
        int place = Arrays.binarySearch(heights, sectionY);
        int next = (place >= 0 ? place : -place - 1) - 1;
        return next >= 0 ? heights[next] : NONE_BELOW;
    }
}
