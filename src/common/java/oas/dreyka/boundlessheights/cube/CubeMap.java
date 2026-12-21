package oas.dreyka.boundlessheights.cube;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.Collection;

/**
 * The loaded cubes of one column, by section.
 *
 * <p>The map is replaced, never edited, because the light thread and the path finder read it while the world thread
 * loads and unloads cubes.
 */
final class CubeMap {
    private static final Int2ObjectOpenHashMap<Cube> NONE = new Int2ObjectOpenHashMap<>();

    private volatile Int2ObjectOpenHashMap<Cube> cubes = NONE;

    Cube get(int sectionY) {
        return cubes.get(sectionY);
    }

    boolean contains(int sectionY) {
        return cubes.containsKey(sectionY);
    }

    Collection<Cube> values() {
        return cubes.values();
    }

    boolean isEmpty() {
        return cubes.isEmpty();
    }

    void put(Cube cube) {
        Int2ObjectOpenHashMap<Cube> next = cubes.clone();
        next.put(cube.y(), cube);
        cubes = next;
    }

    Cube remove(int sectionY) {
        if (!cubes.containsKey(sectionY)) {
            return null;
        }
        Int2ObjectOpenHashMap<Cube> next = cubes.clone();
        Cube removed = next.remove(sectionY);
        cubes = next;
        return removed;
    }

    void clear() {
        cubes = NONE;
    }

    /** The highest loaded section under the given one and above the given floor, or that floor. */
    int highestBelow(int sectionY, int floor) {
        int best = floor;
        for (Int2ObjectMap.Entry<Cube> entry : cubes.int2ObjectEntrySet()) {
            int y = entry.getIntKey();
            if (y < sectionY && y > best) {
                best = y;
            }
        }
        return best;
    }
}
