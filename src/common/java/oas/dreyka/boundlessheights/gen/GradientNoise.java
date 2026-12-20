package oas.dreyka.boundlessheights.gen;

/** Smooth 3D noise between about -1 and 1. Holds no state after construction, so every thread may share it. */
public final class GradientNoise {
    private static final int[][] GRADIENTS = {
        {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
        {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}, {1, 1, 0}, {0, -1, 1}, {-1, 1, 0}, {0, -1, -1}};

    private final long seed;

    public GradientNoise(long seed) {
        this.seed = seed;
    }

    public double at(double x, double y, double z) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        int z0 = (int) Math.floor(z);
        double dx = x - x0;
        double dy = y - y0;
        double dz = z - z0;
        double u = fade(dx);
        double v = fade(dy);
        double w = fade(dz);
        double near = mix(v,
            mix(u, corner(x0, y0, z0, dx, dy, dz), corner(x0 + 1, y0, z0, dx - 1, dy, dz)),
            mix(u, corner(x0, y0 + 1, z0, dx, dy - 1, dz), corner(x0 + 1, y0 + 1, z0, dx - 1, dy - 1, dz)));
        double far = mix(v,
            mix(u, corner(x0, y0, z0 + 1, dx, dy, dz - 1), corner(x0 + 1, y0, z0 + 1, dx - 1, dy, dz - 1)),
            mix(u, corner(x0, y0 + 1, z0 + 1, dx, dy - 1, dz - 1), corner(x0 + 1, y0 + 1, z0 + 1, dx - 1, dy - 1, dz - 1)));
        return mix(w, near, far);
    }

    private double corner(int x, int y, int z, double dx, double dy, double dz) {
        int[] gradient = GRADIENTS[(int) (mixSeed(seed, x, y, z) & 15)];
        return gradient[0] * dx + gradient[1] * dy + gradient[2] * dz;
    }

    /** Turns a seed and a position into well spread bits, the same for every run. */
    public static long mixSeed(long seed, int x, int y, int z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return h ^ h >>> 31;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double mix(double t, double a, double b) {
        return a + t * (b - a);
    }
}
