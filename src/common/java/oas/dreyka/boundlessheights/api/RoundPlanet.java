package oas.dreyka.boundlessheights.api;

import net.minecraft.world.level.block.state.BlockState;

/**
 * A ball of blocks, the simplest planet to make: say where it is, how big, and which block goes at which depth.
 * {@link #relief} gives it hills and hollows.
 */
public abstract class RoundPlanet implements Planet, PlanetGround {
    private final String id;
    private final int x;
    private final int y;
    private final int z;
    private final int radius;
    private final int highestRelief;
    private final PlanetBox box;

    /** Where the ball is and how big: its middle block and its radius in blocks. */
    public record Sphere(int x, int y, int z, int radius) {
    }

    /**
     * @param highestRelief the most {@link #relief} ever answers
     * @param air blocks around the ball that still belong to it
     */
    protected RoundPlanet(String id, Sphere sphere, int highestRelief, int air) {
        this.id = id;
        this.x = sphere.x();
        this.y = sphere.y();
        this.z = sphere.z();
        this.radius = sphere.radius();
        this.highestRelief = highestRelief;
        this.box = PlanetBox.around(x, y, z, Math.addExact(radius, highestRelief + air));
    }

    /**
     * Block of the ball itself.
     *
     * @param depth 0 for the surface, 1 for the block under it, and so on, whichever side it is seen from
     */
    protected abstract BlockState block(int blockX, int blockY, int blockZ, int depth);

    /** Blocks added to the surface of a column, or taken from it when negative. */
    protected int relief(int blockX, int blockZ, boolean upperHalf) {
        return 0;
    }

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final PlanetBox box() {
        return box;
    }

    @Override
    public final PlanetGround ground() {
        return this;
    }

    /** Half the thickness of the smooth ball at this place, or -1 beside it. */
    private int reach(int blockX, int blockZ) {
        long dx = blockX - x;
        long dz = blockZ - z;
        long left = (long) radius * radius - dx * dx - dz * dz;
        return left < 0 ? -1 : (int) Math.sqrt(left);
    }

    /** Distance from the middle height to the surface, or -1 where there is nothing. */
    private int half(int blockX, int blockZ, boolean upperHalf) {
        int reach = reach(blockX, blockZ);
        return reach < 0 ? -1 : Math.max(-1, reach + relief(blockX, blockZ, upperHalf));
    }

    @Override
    public final int top(int blockX, int blockZ) {
        int half = half(blockX, blockZ, true);
        return half < 0 ? NOTHING : y + half + 1;
    }

    @Override
    public final int bottom(int blockX, int blockZ) {
        return y - Math.max(0, half(blockX, blockZ, false));
    }

    @Override
    public final void fill(PlanetSection section) {
        if (isBeside(section)) {
            return;
        }
        for (int blockX = section.minX(); blockX < section.minX() + 16; blockX++) {
            for (int blockZ = section.minZ(); blockZ < section.minZ() + 16; blockZ++) {
                fillColumn(section, blockX, blockZ);
            }
        }
    }

    /** A column is made of two halves meeting at the middle height, each with its own relief. */
    private void fillColumn(PlanetSection section, int blockX, int blockZ) {
        int lowest = section.minY();
        int highest = lowest + 15;
        int up = highest >= y ? half(blockX, blockZ, true) : -1;
        for (int blockY = Math.max(y, lowest); blockY <= Math.min(y + up, highest); blockY++) {
            section.set(blockX, blockY, blockZ, block(blockX, blockY, blockZ, depth(blockX, blockY, blockZ, y + up - blockY)));
        }
        int down = lowest < y ? half(blockX, blockZ, false) : -1;
        for (int blockY = Math.max(y - down, lowest); down >= 0 && blockY <= Math.min(y - 1, highest); blockY++) {
            section.set(blockX, blockY, blockZ, block(blockX, blockY, blockZ, depth(blockX, blockY, blockZ, blockY - (y - down))));
        }
    }

    /** On the steep sides the nearest air is beside a block, not above it. */
    private int depth(int blockX, int blockY, int blockZ, int vertical) {
        double dx = blockX - x;
        double dy = blockY - y;
        double dz = blockZ - z;
        return Math.max(0, Math.min(vertical, (int) (radius - Math.sqrt(dx * dx + dy * dy + dz * dz))));
    }

    /** True when even the nearest block of the section is past the highest hill: most of the box around a ball is air. */
    private boolean isBeside(PlanetSection section) {
        long dx = gap(x, section.minX());
        long dy = gap(y, section.minY());
        long dz = gap(z, section.minZ());
        long far = (long) radius + highestRelief;
        return dx * dx + dz * dz > (long) radius * radius || dx * dx + dy * dy + dz * dz > far * far;
    }

    /** Distance on one axis from the center to the nearest block of a section. */
    private static long gap(int center, int lowest) {
        return Math.max(0, Math.max((long) lowest - center, (long) center - (lowest + 15)));
    }
}
