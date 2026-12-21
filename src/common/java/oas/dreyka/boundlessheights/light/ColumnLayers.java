package oas.dreyka.boundlessheights.light;

import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntPredicate;
import oas.dreyka.boundlessheights.cube.height.SortedHeights;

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
        columns.compute(column, (key, heights) -> SortedHeights.with(heights == null ? EMPTY : heights, sectionY));
    }

    public void remove(long column, int sectionY) {
        columns.computeIfPresent(column, (key, heights) -> {
            int[] next = SortedHeights.without(heights, sectionY);
            return next.length == 0 ? null : next;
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

    /** The next height under this one that passes the test, or {@link #NONE_BELOW}. */
    public int below(long column, int sectionY, IntPredicate test) {
        int next = below(column, sectionY);
        while (next != NONE_BELOW && !test.test(next)) {
            next = below(column, next);
        }
        return next;
    }
}
