package oas.dreyka.boundlesscosmos.cube.pos;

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
    /** Where the border of the world stands: one chunk before the furthest block. */
    public static final int BORDER = LIMIT - 16;
    public static final int SECTION_LIMIT = LIMIT >> 4;

    private static final long BLOCK_MASK = (1L << Zones.SHIFT) - 1;
    private static final int BLOCK_ZONE_SHIFT = 3 * Zones.SHIFT;
    /** Blocks per side of a section, as a power of two. */
    private static final int SECTION_SHIFT = 4;
    private static final int SECTION_BITS = Zones.SHIFT - SECTION_SHIFT;
    private static final int SECTION_MASK = (1 << SECTION_BITS) - 1;
    private static final int SECTION_ZONE_SHIFT = 3 * SECTION_BITS;

    private static volatile boolean vanillaWire;

    private WidePos() {
    }

    public static long pack(int x, int y, int z) {
        return (long) Zones.number(x >> Zones.SHIFT, y >> Zones.SHIFT, z >> Zones.SHIFT) << BLOCK_ZONE_SHIFT
            | (x & BLOCK_MASK) << 2 * Zones.SHIFT | (z & BLOCK_MASK) << Zones.SHIFT | y & BLOCK_MASK;
    }

    public static int x(long packed) {
        return Zones.x((int) (packed >>> BLOCK_ZONE_SHIFT)) << Zones.SHIFT | (int) (packed >>> 2 * Zones.SHIFT & BLOCK_MASK);
    }

    public static int y(long packed) {
        return Zones.y((int) (packed >>> BLOCK_ZONE_SHIFT)) << Zones.SHIFT | (int) (packed & BLOCK_MASK);
    }

    public static int z(long packed) {
        return Zones.z((int) (packed >>> BLOCK_ZONE_SHIFT)) << Zones.SHIFT | (int) (packed >>> Zones.SHIFT & BLOCK_MASK);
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
        return block >>> BLOCK_ZONE_SHIFT << SECTION_ZONE_SHIFT
            | (block >>> 2 * Zones.SHIFT + SECTION_SHIFT & SECTION_MASK) << 2 * SECTION_BITS
            | (block >>> Zones.SHIFT + SECTION_SHIFT & SECTION_MASK) << SECTION_BITS
            | block >>> SECTION_SHIFT & SECTION_MASK;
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
