package oas.dreyka.boundlessheights.gen;

import java.util.Arrays;
import java.util.SplittableRandom;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import oas.dreyka.boundlessheights.config.Settings;

/**
 * Makes the ground below the normal world: rock, caves, lava lakes and ores, without end.
 *
 * <p>A cube depends only on the world seed and its position. It can therefore be made on any thread, and a cube nobody
 * changed is never written to disk: it comes back identical.
 */
public final class DeepGenerator {
    /** Noise is computed every 4 blocks and blended in between, as the game does. */
    private static final int STEP = 4;
    private static final int POINTS = 16 / STEP + 1;
    private static final double TUNNEL_RADIUS = 0.085;

    private final DeepRocks rocks;
    private final long seed;
    private final GradientNoise caverns;
    private final GradientNoise tunnelsA;
    private final GradientNoise tunnelsB;

    private DeepGenerator(DeepRocks rocks, long seed) {
        this.rocks = rocks;
        this.seed = seed;
        this.caverns = new GradientNoise(seed ^ 0x6361766572L);
        this.tunnelsA = new GradientNoise(seed ^ 0x74756E6E41L);
        this.tunnelsB = new GradientNoise(seed ^ 0x74756E6E42L);
    }

    /** The generator of this world, or null where nothing but void lies below (the End, flat and empty worlds). */
    public static DeepGenerator forLevel(ServerLevel level) {
        if (!(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator noise)) {
            return null;
        }
        DeepRocks rocks = rocksUnder(noise.generatorSettings());
        return rocks == null ? null : new DeepGenerator(rocks, level.getSeed());
    }

    /** What lies under worlds of this kind, or null for the void. */
    private static DeepRocks rocksUnder(Holder<NoiseGeneratorSettings> settings) {
        BlockState fluid = settings.value().defaultFluid();
        if (!Settings.generateBelow() || fluid.isAir() || settings.is(NoiseGeneratorSettings.END) || settings.is(NoiseGeneratorSettings.FLOATING_ISLANDS)) {
            return null;
        }
        return fluid.is(Blocks.LAVA) ? DeepRocks.NETHER : DeepRocks.OVERWORLD;
    }

    public BlockState rock() {
        return rocks.rock();
    }

    /** Fills an empty section with the ground of that position. */
    public void fill(LevelChunkSection section, int sectionX, int sectionY, int sectionZ) {
        SplittableRandom random = new SplittableRandom(GradientNoise.mixSeed(seed, sectionX, sectionY, sectionZ));
        BlockState[] blocks = new BlockState[4096];
        Arrays.fill(blocks, rocks.rock());
        for (DeepRocks.Vein patch : rocks.patches()) {
            place(blocks, patch, patch.tries(), random, Math.cbrt(patch.size() * 0.24));
        }
        double richness = Settings.oreAmount();
        if (Settings.deepOres()) {
            for (DeepRocks.Vein ore : rocks.ores()) {
                place(blocks, ore, ore.tries() * richness, random, Math.cbrt(ore.size() * 0.36));
            }
        }
        if (Settings.deepCaves()) {
            carve(blocks, sectionX, sectionY, sectionZ);
        }
        section.acquire();
        try {
            for (int i = 0; i < 4096; i++) {
                if (!blocks[i].isAir()) {
                    section.setBlockState(i & 15, i >> 8, i >> 4 & 15, blocks[i], false);
                }
            }
        } finally {
            section.release();
        }
    }

    /** Veins are stretched balls that stay inside their cube, so a cube never needs its neighbours. */
    private void place(BlockState[] blocks, DeepRocks.Vein vein, double wanted, SplittableRandom random, double radius) {
        int tries = (int) wanted + (random.nextDouble() < wanted % 1 ? 1 : 0);
        for (int i = 0; i < tries; i++) {
            double stretchX = 0.7 + random.nextDouble() * 0.7;
            double stretchY = 0.7 + random.nextDouble() * 0.7;
            double stretchZ = 1 / (stretchX * stretchY);
            double centerX = random.nextDouble() * 16;
            double centerY = random.nextDouble() * 16;
            double centerZ = random.nextDouble() * 16;
            int reach = (int) Math.ceil(radius * 2.1);
            for (int y = Math.max(0, (int) centerY - reach); y <= Math.min(15, (int) centerY + reach); y++) {
                for (int z = Math.max(0, (int) centerZ - reach); z <= Math.min(15, (int) centerZ + reach); z++) {
                    for (int x = Math.max(0, (int) centerX - reach); x <= Math.min(15, (int) centerX + reach); x++) {
                        double dx = (x + 0.5 - centerX) / stretchX;
                        double dy = (y + 0.5 - centerY) / stretchY;
                        double dz = (z + 0.5 - centerZ) / stretchZ;
                        double rough = 0.75 + random.nextDouble() * 0.5;
                        if (dx * dx + dy * dy + dz * dz < radius * radius * rough) {
                            blocks[y << 8 | z << 4 | x] = vein.block();
                        }
                    }
                }
            }
        }
    }

    private void carve(BlockState[] blocks, int sectionX, int sectionY, int sectionZ) {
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
