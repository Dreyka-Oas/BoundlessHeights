package oas.dreyka.boundlessheights.cube;

/**
 * Packs block and section positions in 64 bits without giving up any distance, on any axis. The game keeps 26 bits for
 * X and Z and 12 for the height; here each axis has the 16 bits of its place in a zone, and the rest is the number of
 * the zone (see {@link Zones}). Y stays in the lowest bits because the light engine clears its low four bits directly.
 *
 * <pre>
 * block    zone 16 | x 16 | z 16 | y 16
 * section  zone 28 | x 12 | z 12 | y 12
 * </pre>
 *
 * <p>The game's own layout is still needed on the wire when the client plays on a server without the mod.
 */
public final class WidePos {
    /**
     * Furthest block from the origin, on the three axes. Whole numbers go twice as far, but the game adds two positions
     * together to find a middle, and that sum has to fit too.
     */
    public static final int LIMIT = 1_000_000_000;
    public static final int SECTION_LIMIT = LIMIT >> 4;

    private static final int SECTION_BITS = Zones.SHIFT - 4;
    private static final int SECTION_MASK = (1 << SECTION_BITS) - 1;
    private static final int SECTION_ZONE_SHIFT = 3 * SECTION_BITS;

    private static volatile boolean vanillaWire;

    private WidePos() {
    }

    public static long pack(int x, int y, int z) {
        return (long) Zones.number(x >> 16, y >> 16, z >> 16) << 48 | (x & 0xFFFFL) << 32 | (z & 0xFFFFL) << 16 | y & 0xFFFFL;
    }

    public static int x(long packed) {
        return Zones.x((int) (packed >>> 48)) << 16 | (int) (packed >>> 32) & 0xFFFF;
    }

    public static int y(long packed) {
        return Zones.y((int) (packed >>> 48)) << 16 | (int) packed & 0xFFFF;
    }

    public static int z(long packed) {
        return Zones.z((int) (packed >>> 48)) << 16 | (int) (packed >>> 16) & 0xFFFF;
    }

    public static long packSection(int x, int y, int z) {
        long zone = Zones.number(x >> SECTION_BITS, y >> SECTION_BITS, z >> SECTION_BITS);
        return zone << SECTION_ZONE_SHIFT | (long) (x & SECTION_MASK) << 2 * SECTION_BITS | (long) (z & SECTION_MASK) << SECTION_BITS | y & SECTION_MASK;
    }

    public static int sectionX(long packed) {
        return Zones.x((int) (packed >>> SECTION_ZONE_SHIFT)) << SECTION_BITS | (int) (packed >>> 2 * SECTION_BITS) & SECTION_MASK;
    }

    public static int sectionY(long packed) {
        return Zones.y((int) (packed >>> SECTION_ZONE_SHIFT)) << SECTION_BITS | (int) packed & SECTION_MASK;
    }

    public static int sectionZ(long packed) {
        return Zones.z((int) (packed >>> SECTION_ZONE_SHIFT)) << SECTION_BITS | (int) (packed >>> SECTION_BITS) & SECTION_MASK;
    }

    /** Section holding a block: both use the same zones, so nothing has to be looked up. */
    public static long sectionOf(long block) {
        return block >>> 48 << SECTION_ZONE_SHIFT
            | (block >>> 36 & SECTION_MASK) << 2 * SECTION_BITS
            | (block >>> 20 & SECTION_MASK) << SECTION_BITS
            | block >>> 4 & SECTION_MASK;
    }

    /** The same section moved to height zero: the key of its column. */
    public static long column(long section) {
        long zone = Zones.ground((int) (section >>> SECTION_ZONE_SHIFT));
        return zone << SECTION_ZONE_SHIFT | section & (1L << SECTION_ZONE_SHIFT) - 1 & ~SECTION_MASK;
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

    /** From the game's own layout of a section (22 bits, 22 bits, 20 bits for the height) to ours. */
    public static long fromVanillaSection(long packed) {
        return packSection((int) (packed >> 42), (int) (packed << 44 >> 44), (int) (packed << 22 >> 42));
    }

    /** True while this client talks to a server that only knows the game's layout. */
    public static boolean isVanillaWire() {
        return vanillaWire;
    }

    public static void setVanillaWire(boolean vanilla) {
        vanillaWire = vanilla;
    }
}
