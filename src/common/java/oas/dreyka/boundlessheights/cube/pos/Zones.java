package oas.dreyka.boundlessheights.cube.pos;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Numbers the zones of the world, boxes of 65,536 blocks a side, so that a position of any size fits in 64 bits: the
 * place inside the zone, and the number of the zone.
 *
 * <p>The 4,096 zones around the origin, about 524,000 blocks each way, have a number worked out from their place: no
 * memory is read there. Zones further away get the next free number the first time they are used. Numbers only mean
 * something in this running game: they are never saved nor sent.
 */
public final class Zones {
    /** Blocks per side of a zone, as a power of two. */
    static final int SHIFT = 16;

    private static final long SIDE_MASK = (1L << SHIFT) - 1;
    private static final int NEAR = 4096;
    /** The last numbers are left out: the game uses the largest and the smallest long as "nothing". */
    private static final int LAST = 0x7FFE;
    private static final int CACHE_MASK = 255;

    private record Zone(long place, int number) {
    }

    private static final ConcurrentHashMap<Long, Zone> FAR = new ConcurrentHashMap<>();
    /** Place of each numbered zone; the number is handed out only once its place is written here. */
    private static final long[] PLACES = new long[LAST + 1];
    /** Number of the zone of the same column at height zero, plus one; 0 = not looked up yet. */
    private static final int[] GROUNDS = new int[LAST + 1];
    /** Last zones looked up. Threads may overwrite each other: an entry is whole or missing, never wrong. */
    private static final Zone[] RECENT = new Zone[CACHE_MASK + 1];
    private static int next = NEAR;

    private Zones() {
    }

    /** Number of the zone at these zone coordinates. */
    static int number(int x, int y, int z) {
        if (((x + 8 | y + 8 | z + 8) & ~15) == 0) {
            return (x & 15) << 8 | (z & 15) << 4 | y & 15;
        }
        long place = (x & SIDE_MASK) << 2 * SHIFT | (z & SIDE_MASK) << SHIFT | y & SIDE_MASK;
        int slot = (x * 31 + z) * 31 + y & CACHE_MASK;
        Zone recent = RECENT[slot];
        if (recent == null || recent.place != place) {
            recent = FAR.get(place);
            if (recent == null) {
                recent = FAR.computeIfAbsent(place, Zones::add);
            }
            RECENT[slot] = recent;
        }
        return recent.number;
    }

    private static synchronized Zone add(long place) {
        if (next > LAST) {
            throw new IllegalStateException("Boundless Heights: more than " + (LAST - NEAR) + " far zones visited since the game was started, restart it");
        }
        PLACES[next] = place;
        return new Zone(place, next++);
    }

    static int x(int number) {
        return number < NEAR ? number << 20 >> 28 : (short) (PLACES[number] >> 32);
    }

    static int y(int number) {
        return number < NEAR ? number << 28 >> 28 : (short) PLACES[number];
    }

    static int z(int number) {
        return number < NEAR ? number << 24 >> 28 : (short) (PLACES[number] >> 16);
    }

    /** The zone of the same column that holds height zero. */
    static int ground(int number) {
        if (number < NEAR) {
            return number & ~15;
        }
        int ground = GROUNDS[number];
        if (ground == 0) {
            ground = number(x(number), 0, z(number)) + 1;
            GROUNDS[number] = ground;
        }
        return ground - 1;
    }
}
