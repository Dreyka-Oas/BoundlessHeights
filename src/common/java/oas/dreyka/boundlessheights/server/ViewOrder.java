package oas.dreyka.boundlessheights.server;

import java.util.Arrays;

/** Offsets of all the cubes around a player, nearest first. One list is shared by every player with the same distances. */
final class ViewOrder {
    private static ViewOrder last;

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
                    order[count++] = (long) (x * x + y * y + z * z) << 32 | (x + 512) << 20 | (y + 512) << 10 | z + 512;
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
        if (last == null || last.horizontal != horizontal || last.vertical != vertical) {
            last = new ViewOrder(horizontal, vertical);
        }
        return last;
    }

    int size() {
        return offsets.length;
    }

    int x(int index) {
        return (offsets[index] >> 20 & 1023) - 512;
    }

    int y(int index) {
        return (offsets[index] >> 10 & 1023) - 512;
    }

    int z(int index) {
        return (offsets[index] & 1023) - 512;
    }
}
