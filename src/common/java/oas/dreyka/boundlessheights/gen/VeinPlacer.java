package oas.dreyka.boundlessheights.gen;

import java.util.SplittableRandom;
import net.minecraft.world.level.block.state.BlockState;

/** Puts veins in the blocks of one cube. They stay inside it, so a cube never needs its neighbours. */
final class VeinPlacer {
    /** How far a stretched ball may go past its radius. */
    private static final double REACH = 2.1;
    private static final double SHORTEST_STRETCH = 0.7;
    private static final double STRETCH_RANGE = 0.7;
    private static final double SMOOTHEST_EDGE = 0.75;
    private static final double EDGE_ROUGHNESS = 0.5;
    private static final int CUBE_SIDE = 16;

    private final BlockState[] blocks;
    private final SplittableRandom random;

    VeinPlacer(BlockState[] blocks, SplittableRandom random) {
        this.blocks = blocks;
        this.random = random;
    }

    /**
     * @param tries  how many veins; the fraction is the chance of one more
     * @param radius in blocks
     */
    void place(BlockState block, double tries, double radius) {
        int count = (int) tries + (random.nextDouble() < tries % 1 ? 1 : 0);
        for (int i = 0; i < count; i++) {
            new Ball(block, radius).fill();
        }
    }

    /** One vein: a ball stretched along the three axes, with a rough edge. */
    private final class Ball {
        private final BlockState block;
        private final double radius;
        private final int reach;
        private final double stretchX = SHORTEST_STRETCH + random.nextDouble() * STRETCH_RANGE;
        private final double stretchY = SHORTEST_STRETCH + random.nextDouble() * STRETCH_RANGE;
        private final double stretchZ = 1 / (stretchX * stretchY);
        private final double centerX = random.nextDouble() * CUBE_SIDE;
        private final double centerY = random.nextDouble() * CUBE_SIDE;
        private final double centerZ = random.nextDouble() * CUBE_SIDE;

        private Ball(BlockState block, double radius) {
            this.block = block;
            this.radius = radius;
            this.reach = (int) Math.ceil(radius * REACH);
        }

        private void fill() {
            for (int y = first(centerY); y <= last(centerY); y++) {
                for (int z = first(centerZ); z <= last(centerZ); z++) {
                    for (int x = first(centerX); x <= last(centerX); x++) {
                        fillAt(x, y, z);
                    }
                }
            }
        }

        private int first(double center) {
            return Math.max(0, (int) center - reach);
        }

        private int last(double center) {
            return Math.min(CUBE_SIDE - 1, (int) center + reach);
        }

        private void fillAt(int x, int y, int z) {
            double dx = (x + 0.5 - centerX) / stretchX;
            double dy = (y + 0.5 - centerY) / stretchY;
            double dz = (z + 0.5 - centerZ) / stretchZ;
            double rough = SMOOTHEST_EDGE + random.nextDouble() * EDGE_ROUGHNESS;
            if (dx * dx + dy * dy + dz * dz < radius * radius * rough) {
                blocks[y << 8 | z << 4 | x] = block;
            }
        }
    }
}
