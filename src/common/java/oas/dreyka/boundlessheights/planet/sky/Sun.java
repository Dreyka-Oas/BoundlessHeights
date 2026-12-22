package oas.dreyka.boundlessheights.planet.sky;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.RoundPlanet;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.gen.GradientNoise;

/** The sun every world has: a ball of glowing blocks with dark spots, so hot that whoever comes near catches fire. */
public final class Sun extends RoundPlanet {
    private static final int HIGHEST_RELIEF = 6;
    private static final int HOT_AIR = 64;
    /** Only the skin glows: light from deeper down would cost time and show nowhere. */
    private static final int SKIN = 2;
    private static final long SEED = 0x53554EL;
    private static final double COLOUR_WIDTH = 38;
    private static final double SPOT_LEVEL = 0.38;
    private static final double WAVE_WIDTH = 48;
    /** Each half of the sun reads the wave noise at its own height, so the two halves differ. */
    private static final double UPPER_WAVES = 0.5;
    private static final double LOWER_WAVES = 10.5;

    private static final BlockState ROCK = Blocks.NETHERRACK.defaultBlockState();
    private static final BlockState BRIGHT = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    private static final BlockState WARM = Blocks.SHROOMLIGHT.defaultBlockState();
    private static final BlockState SPOT = Blocks.MAGMA_BLOCK.defaultBlockState();

    private final GradientNoise waves = new GradientNoise(SEED);
    private final GradientNoise colours = new GradientNoise(SEED + 1);

    private final double gravity;
    private final boolean snows;

    public Sun(SkyPlan.Ball ball) {
        super(Planets.SUN, new Sphere(ball.x(), ball.y(), ball.z(), ball.radius()), HIGHEST_RELIEF, HOT_AIR);
        gravity = SkyPlan.fraction(ball.gravity());
        snows = ball.snows();
    }

    @Override
    public BlockState rock() {
        return ROCK;
    }

    @Override
    protected BlockState block(int x, int y, int z, int depth) {
        if (depth >= SKIN) {
            return ROCK;
        }
        double colour = colours.at(x / COLOUR_WIDTH, y / COLOUR_WIDTH, z / COLOUR_WIDTH);
        return colour > SPOT_LEVEL ? SPOT : colour > 0 ? WARM : BRIGHT;
    }

    @Override
    protected int relief(int x, int z, boolean upperHalf) {
        return (int) Math.round(HIGHEST_RELIEF * waves.at(x / WAVE_WIDTH, upperHalf ? UPPER_WAVES : LOWER_WAVES, z / WAVE_WIDTH));
    }

    @Override
    public ResourceKey<Biome> biome(int x, int y, int z) {
        return snows ? Biomes.SNOWY_PLAINS : Biomes.THE_VOID;
    }

    @Override
    public boolean air() {
        return false;
    }

    @Override
    public double gravity() {
        return gravity;
    }

    @Override
    public boolean burns() {
        return Settings.sunBurns();
    }

    @Override
    public float rain(Level level, float normal) {
        return snows ? normal : 0;
    }
}
