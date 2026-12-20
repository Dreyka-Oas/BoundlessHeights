package oas.dreyka.boundlessheights.cube;

/**
 * Packs a block position in 64 bits with room for a tall world: 21 bits for X, 21 for Z and 22 for Y, where the game
 * keeps 26, 26 and 12. Y stays in the lowest bits because the light engine clears its low four bits directly.
 *
 * <p>The game's own layout is still needed on the wire when the client plays on a server without the mod.
 */
public final class WidePos {
    /** Furthest block from the origin, on the three axes. */
    public static final int LIMIT = 1_000_000;
    public static final int SECTION_LIMIT = LIMIT >> 4;

    private static final int HORIZONTAL_BITS = 21;
    private static final int Y_BITS = 22;
    private static final int Z_SHIFT = Y_BITS;
    private static final int X_SHIFT = Y_BITS + HORIZONTAL_BITS;
    private static final long HORIZONTAL_MASK = (1L << HORIZONTAL_BITS) - 1;
    private static final long Y_MASK = (1L << Y_BITS) - 1;

    private static volatile boolean vanillaWire;

    private WidePos() {
    }

    public static long pack(int x, int y, int z) {
        return (x & HORIZONTAL_MASK) << X_SHIFT | (z & HORIZONTAL_MASK) << Z_SHIFT | y & Y_MASK;
    }

    public static int x(long packed) {
        return (int) (packed >> X_SHIFT);
    }

    public static int y(long packed) {
        return (int) (packed << 64 - Y_BITS >> 64 - Y_BITS);
    }

    public static int z(long packed) {
        return (int) (packed << 64 - X_SHIFT >> 64 - HORIZONTAL_BITS);
    }

    public static long packVanilla(int x, int y, int z) {
        return (x & 0x3FFFFFFL) << 38 | (z & 0x3FFFFFFL) << 12 | y & 0xFFFL;
    }

    public static int vanillaX(long packed) {
        return (int) (packed >> 38);
    }

    public static int vanillaY(long packed) {
        return (int) (packed << 52 >> 52);
    }

    public static int vanillaZ(long packed) {
        return (int) (packed << 26 >> 38);
    }

    /** True while this client talks to a server that only knows the game's layout. */
    public static boolean isVanillaWire() {
        return vanillaWire;
    }

    public static void setVanillaWire(boolean vanilla) {
        vanillaWire = vanilla;
    }
}
