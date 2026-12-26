package oas.dreyka.boundlesscosmos.cube.pos;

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
    /** A near zone has these bits per axis in its number: x, then z, then y in the lowest ones. */
    private static final int NEAR_BITS = 4;
    private static final int NEAR_MASK = (1 << NEAR_BITS) - 1;
    /** Near zones go this far on each side of the origin. */
    private static final int NEAR_REACH = 1 << NEAR_BITS - 1;
    private static final int NEAR = 1 << 3 * NEAR_BITS;
    /** Shift that brings the y of a near zone to the top of an int; going back down spreads its sign. */
    private static final int NEAR_TOP = Integer.SIZE - NEAR_BITS;
    /** The last numbers are left out: the game uses the largest and the smallest long as "nothing". */
    private static final int LAST = 0x7FFE;
    private static final int CACHE_MASK = 255;
    private static final int HASH_FACTOR = 31;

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
        if (((x + NEAR_REACH | y + NEAR_REACH | z + NEAR_REACH) & ~NEAR_MASK) == 0) {
            return (x & NEAR_MASK) << 2 * NEAR_BITS | (z & NEAR_MASK) << NEAR_BITS | y & NEAR_MASK;
        }
        long place = (x & SIDE_MASK) << 2 * SHIFT | (z & SIDE_MASK) << SHIFT | y & SIDE_MASK;
        int slot = (x * HASH_FACTOR + z) * HASH_FACTOR + y & CACHE_MASK;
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
            throw new IllegalStateException("Boundless Cosmos: more than " + (LAST - NEAR) + " far zones visited since the game was started, restart it");
        }
        PLACES[next] = place;
        return new Zone(place, next++);
    }

    static int x(int number) {
        return number < NEAR ? number << NEAR_TOP - 2 * NEAR_BITS >> NEAR_TOP : (short) (PLACES[number] >> 2 * SHIFT);
    }

    static int y(int number) {
        return number < NEAR ? number << NEAR_TOP >> NEAR_TOP : (short) PLACES[number];
    }

    static int z(int number) {
        return number < NEAR ? number << NEAR_TOP - NEAR_BITS >> NEAR_TOP : (short) (PLACES[number] >> SHIFT);
    }

    /** The zone of the same column that holds height zero. */
    static int ground(int number) {
        if (number < NEAR) {
            return number & ~NEAR_MASK;
        }
        int ground = GROUNDS[number];
        if (ground == 0) {
            ground = number(x(number), 0, z(number)) + 1;
            GROUNDS[number] = ground;
        }
        return ground - 1;
    }
}
