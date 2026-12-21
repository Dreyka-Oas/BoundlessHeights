package oas.dreyka.boundlessheights.cube.height;

import java.util.Arrays;

/** Section heights in a sorted array that is copied, never edited, so whoever reads the old one is not disturbed. */
public final class SortedHeights {
    private SortedHeights() {
    }

    /** The same array when the height is there already. */
    public static int[] with(int[] heights, int y) {
        int place = Arrays.binarySearch(heights, y);
        if (place >= 0) {
            return heights;
        }
        int[] next = Arrays.copyOf(heights, heights.length + 1);
        System.arraycopy(heights, -place - 1, next, -place, heights.length + place + 1);
        next[-place - 1] = y;
        return next;
    }

    /** The same array when the height is not there. */
    public static int[] without(int[] heights, int y) {
        int place = Arrays.binarySearch(heights, y);
        if (place < 0) {
            return heights;
        }
        int[] next = Arrays.copyOf(heights, heights.length - 1);
        System.arraycopy(heights, place + 1, next, place, next.length - place);
        return next;
    }
}
