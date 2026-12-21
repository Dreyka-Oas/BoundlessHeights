package oas.dreyka.boundlessheights.gen;

import java.util.Arrays;
import java.util.SplittableRandom;
import net.minecraft.core.Holder;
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
    /** Turns a vein size in blocks into its radius cubed. */
    private static final double PATCH_SPREAD = 0.24;
    private static final double ORE_SPREAD = 0.36;

    private final DeepRocks rocks;
    private final long seed;
    private final CaveCarver caves;

    private DeepGenerator(DeepRocks rocks, long seed) {
        this.rocks = rocks;
        this.seed = seed;
        this.caves = new CaveCarver(rocks, seed);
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
        BlockState[] blocks = new BlockState[4096];
        Arrays.fill(blocks, rocks.rock());
        VeinPlacer veins = new VeinPlacer(blocks, new SplittableRandom(GradientNoise.mixSeed(seed, sectionX, sectionY, sectionZ)));
        for (DeepRocks.Vein patch : rocks.patches()) {
            veins.place(patch.block(), patch.tries(), Math.cbrt(patch.size() * PATCH_SPREAD));
        }
        double richness = Settings.oreAmount();
        if (Settings.deepOres()) {
            for (DeepRocks.Vein ore : rocks.ores()) {
                veins.place(ore.block(), ore.tries() * richness, Math.cbrt(ore.size() * ORE_SPREAD));
            }
        }
        if (Settings.deepCaves()) {
            caves.carve(blocks, sectionX, sectionY, sectionZ);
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
}
