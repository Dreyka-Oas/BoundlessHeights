package oas.dreyka.boundlessheights.planet;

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

    private static final BlockState ROCK = Blocks.NETHERRACK.defaultBlockState();
    private static final BlockState BRIGHT = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    private static final BlockState WARM = Blocks.SHROOMLIGHT.defaultBlockState();
    private static final BlockState SPOT = Blocks.MAGMA_BLOCK.defaultBlockState();

    private final GradientNoise waves = new GradientNoise(SEED);
    private final GradientNoise colours = new GradientNoise(SEED + 1);

    private final double gravity;

    public Sun(SkyPlan.Ball ball) {
        super(Planets.SUN, ball.x(), ball.y(), ball.z(), ball.radius(), HIGHEST_RELIEF, HOT_AIR);
        gravity = SkyPlan.fraction(ball.gravity());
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
        double colour = colours.at(x / 38.0, y / 38.0, z / 38.0);
        return colour > 0.38 ? SPOT : colour > 0 ? WARM : BRIGHT;
    }

    @Override
    protected int relief(int x, int z, boolean upperHalf) {
        return (int) Math.round(HIGHEST_RELIEF * waves.at(x / 48.0, upperHalf ? 0.5 : 10.5, z / 48.0));
    }

    @Override
    public ResourceKey<Biome> biome(int x, int y, int z) {
        return Biomes.THE_VOID;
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
        return 0;
    }
}
