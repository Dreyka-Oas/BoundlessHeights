package oas.dreyka.boundlessheights.gen;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import oas.dreyka.boundlessheights.config.Settings;

/** Hollows the caves out of the rock of a cube, and fills their bottom with lava. Any thread. */
final class CaveCarver {
    /** Noise is computed every 4 blocks and blended in between, as the game does. */
    private static final int STEP = 4;
    private static final int POINTS = 16 / STEP + 1;
    private static final double TUNNEL_RADIUS = 0.085;

    private final DeepRocks rocks;
    private final GradientNoise caverns;
    private final GradientNoise tunnelsA;
    private final GradientNoise tunnelsB;

    CaveCarver(DeepRocks rocks, long seed) {
        this.rocks = rocks;
        this.caverns = new GradientNoise(seed ^ 0x6361766572L);
        this.tunnelsA = new GradientNoise(seed ^ 0x74756E6E41L);
        this.tunnelsB = new GradientNoise(seed ^ 0x74756E6E42L);
    }

    void carve(BlockState[] blocks, int sectionX, int sectionY, int sectionZ) {
        int originX = SectionPos.sectionToBlockCoord(sectionX);
        int originY = SectionPos.sectionToBlockCoord(sectionY);
        int originZ = SectionPos.sectionToBlockCoord(sectionZ);
        double[] cavern = new double[POINTS * POINTS * POINTS];
        double[] tunnelA = new double[cavern.length];
        double[] tunnelB = new double[cavern.length];
        for (int i = 0, y = 0; y < POINTS; y++) {
            for (int z = 0; z < POINTS; z++) {
                for (int x = 0; x < POINTS; x++, i++) {
                    double px = originX + x * STEP;
                    double py = originY + y * STEP;
                    double pz = originZ + z * STEP;
                    cavern[i] = caverns.at(px / 72, py / 44, pz / 72) + 0.35 * caverns.at(px / 24 + 900, py / 18, pz / 24);
                    tunnelA[i] = tunnelsA.at(px / 46, py / 34, pz / 46);
                    tunnelB[i] = tunnelsB.at(px / 46, py / 34, pz / 46);
                }
            }
        }
        double tunnel = TUNNEL_RADIUS * Settings.caveSize();
        double cavernLimit = rocks.caveWidth() / Settings.caveSize();
        for (int i = 0; i < 4096; i++) {
            int x = i & 15;
            int z = i >> 4 & 15;
            int y = i >> 8;
            double a = blend(tunnelA, x, y, z);
            double b = blend(tunnelB, x, y, z);
            int heightInLevel = Math.floorMod(originY + y, rocks.lavaPeriod());
            double narrowing = Math.max(0, 9 - (rocks.lavaPeriod() - heightInLevel)) * 0.05;
            if (a * a + b * b < tunnel * tunnel || blend(cavern, x, y, z) > cavernLimit + narrowing) {
                blocks[i] = hollow(blocks[i], heightInLevel);
            }
        }
    }

    /** Lava fills the bottom of each level; one layer of rock under it keeps it from pouring into the next one. */
    private BlockState hollow(BlockState block, int heightInLevel) {
        if (heightInLevel < rocks.lavaDepth()) {
            return (Settings.deepLava() ? Blocks.LAVA : Blocks.AIR).defaultBlockState();
        }
        return heightInLevel == rocks.lavaPeriod() - 1 ? block : Blocks.AIR.defaultBlockState();
    }

    private static double blend(double[] values, int x, int y, int z) {
        int index = (y / STEP * POINTS + z / STEP) * POINTS + x / STEP;
        double tx = x % STEP / (double) STEP;
        double ty = y % STEP / (double) STEP;
        double tz = z % STEP / (double) STEP;
        int up = POINTS * POINTS;
        double low = plane(values, index, tx, tz);
        double high = plane(values, index + up, tx, tz);
        return low + ty * (high - low);
    }

    private static double plane(double[] values, int index, double tx, double tz) {
        double near = values[index] + tx * (values[index + 1] - values[index]);
        double far = values[index + POINTS] + tx * (values[index + POINTS + 1] - values[index + POINTS]);
        return near + tz * (far - near);
    }
}
