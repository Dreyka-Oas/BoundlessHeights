package oas.dreyka.boundlesscosmos.server.view;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;

/** Offsets of all the cubes around a player, nearest first. One list is shared by every player with the same distances. */
final class ViewOrder {
    private static final int DISTANCE_SHIFT = 32;
    private static final int AXIS_BITS = 10;
    private static final int AXIS_MASK = (1 << AXIS_BITS) - 1;
    private static final int OFFSET = 1 << AXIS_BITS - 1;

    /** One per pair of distances in use: few, since both have a small maximum. */
    private static final Long2ObjectOpenHashMap<ViewOrder> ORDERS = new Long2ObjectOpenHashMap<>();

    final int horizontal;
    final int vertical;
    private final int[] offsets;

    private ViewOrder(int horizontal, int vertical) {
        this.horizontal = horizontal;
        this.vertical = vertical;
        long[] order = new long[(2 * horizontal + 1) * (2 * horizontal + 1) * (2 * vertical + 1)];
        int count = 0;
        for (int y = -vertical; y <= vertical; y++) {
            for (int z = -horizontal; z <= horizontal; z++) {
                for (int x = -horizontal; x <= horizontal; x++) {
                    order[count++] = (long) (x * x + y * y + z * z) << DISTANCE_SHIFT
                        | (x + OFFSET) << 2 * AXIS_BITS | (y + OFFSET) << AXIS_BITS | z + OFFSET;
                }
            }
        }
        Arrays.sort(order);
        offsets = new int[count];
        for (int i = 0; i < count; i++) {
            offsets[i] = (int) order[i];
        }
    }

    static synchronized ViewOrder of(int horizontal, int vertical) {
        long distances = (long) horizontal << Integer.SIZE | vertical;
        ViewOrder order = ORDERS.get(distances);
        if (order == null) {
            order = new ViewOrder(horizontal, vertical);
            ORDERS.put(distances, order);
        }
        return order;
    }

    int size() {
        return offsets.length;
    }

    int x(int index) {
        return (offsets[index] >> 2 * AXIS_BITS & AXIS_MASK) - OFFSET;
    }

    int y(int index) {
        return (offsets[index] >> AXIS_BITS & AXIS_MASK) - OFFSET;
    }

    int z(int index) {
        return (offsets[index] & AXIS_MASK) - OFFSET;
    }
}
