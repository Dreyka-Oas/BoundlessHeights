package oas.dreyka.boundlesscosmos.cube;

import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

/** Sections of one chunk whose cube was changed by someone, so it is on disk or about to be. World thread only, but for the list. */
public final class StoredCubes {
    private final IntOpenHashSet sections = new IntOpenHashSet();
    /** Taken back by the thread of the files when a write fails. */
    private volatile boolean listed;

    public boolean contains(int sectionY) {
        return sections.contains(sectionY);
    }

    public boolean isEmpty() {
        return sections.isEmpty();
    }

    public int[] toIntArray() {
        return sections.toIntArray();
    }

    public void add(int sectionY) {
        if (sections.add(sectionY)) {
            listed = false;
        }
    }

    /** Nothing readable is left of that cube. */
    public void forget(int sectionY) {
        if (sections.remove(sectionY)) {
            listed = false;
        }
    }

    /** The lowest of the stored cubes and of the given height. */
    public int lowest(int sectionY) {
        int lowest = sectionY;
        for (int y : sections) {
            lowest = Math.min(lowest, y);
        }
        return lowest;
    }

    /** The highest stored section under the given one and above the given floor, or that floor. */
    int highestBelow(int sectionY, int floor) {
        int best = floor;
        IntIterator iterator = sections.iterator();
        while (iterator.hasNext()) {
            int y = iterator.nextInt();
            if (y < sectionY && y > best) {
                best = y;
            }
        }
        return best;
    }

    /** True while the list of cubes on disk, apart from the chunk file, is the same as these sections. */
    public boolean isListed() {
        return listed;
    }

    public void setListed(boolean value) {
        listed = value;
    }
}
