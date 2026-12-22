package oas.dreyka.boundlessheights.planet.sky;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.RoundPlanet;
import oas.dreyka.boundlessheights.gen.GradientNoise;

/** The moon every world has: grey rock full of craters, dark plains, little gravity, and nobody living there. */
public final class Moon extends RoundPlanet {
    private static final int HIGHEST_RELIEF = 12;
    private static final int AIR = 96;
    private static final int CRUST = 4;
    /** One crater at most in each square of this width. */
    private static final int CRATER_SPACING = 72;
    private static final int SMALLEST_CRATER = 6;
    private static final int CRATER_SIZES = 19;
    /** How far the raised rim of a crater goes, compared with the hollow. */
    private static final double RIM = 1.35;
    /** Height of the rim top, as a share of the crater depth. */
    private static final double RIM_HEIGHT = 0.25;
    private static final int CRATER_SIZE_PER_DEPTH = 3;
    /** The crater centre moves this far, at most, from the corner of its square. */
    private static final int CRATER_SHIFT_MASK = 63;
    private static final double PLAIN_WIDTH = 170;
    private static final double PLAIN_LEVEL = 0.12;
    private static final double HILL_WIDTH = 60;
    private static final int HILL_HEIGHT = 4;
    /** Each half of the moon reads the hill noise at its own height, so the two halves differ. */
    private static final double HALF_NOISE_GAP = 10.5;
    private static final long SEED = 0x4D4F4F4EL;

    private static final BlockState ROCK = Blocks.STONE.defaultBlockState();
    private static final BlockState HIGHLAND = Blocks.ANDESITE.defaultBlockState();
    private static final BlockState PLAIN = Blocks.TUFF.defaultBlockState();

    private final GradientNoise hills = new GradientNoise(SEED);
    private final GradientNoise plains = new GradientNoise(SEED + 1);

    private final double gravity;
    private final boolean snows;

    public Moon(SkyPlan.Ball ball) {
        super(Planets.MOON, new Sphere(ball.x(), ball.y(), ball.z(), ball.radius()), HIGHEST_RELIEF, AIR);
        gravity = SkyPlan.fraction(ball.gravity());
        snows = ball.snows();
    }

    @Override
    public BlockState rock() {
        return ROCK;
    }

    @Override
    protected BlockState block(int x, int y, int z, int depth) {
        if (depth >= CRUST) {
            return ROCK;
        }
        return plains.at(x / PLAIN_WIDTH, y / PLAIN_WIDTH, z / PLAIN_WIDTH) > PLAIN_LEVEL ? PLAIN : HIGHLAND;
    }

    @Override
    protected int relief(int x, int z, boolean upperHalf) {
        int side = upperHalf ? 0 : 1;
        double height = HILL_HEIGHT * hills.at(x / HILL_WIDTH, side * HALF_NOISE_GAP, z / HILL_WIDTH);
        int squareX = Math.floorDiv(x, CRATER_SPACING);
        int squareZ = Math.floorDiv(z, CRATER_SPACING);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                height += crater(squareX + i, squareZ + j, side, x, z);
            }
        }
        return (int) Math.round(Math.max(-HIGHEST_RELIEF, Math.min(HIGHEST_RELIEF, height)));
    }

    /** What the crater of a square adds at a place: a bowl, then a rim fading out. */
    private static double crater(int squareX, int squareZ, int side, int x, int z) {
        long luck = GradientNoise.mixSeed(SEED, squareX, side, squareZ);
        int centerX = squareX * CRATER_SPACING + (int) (luck >>> 8 & CRATER_SHIFT_MASK);
        int centerZ = squareZ * CRATER_SPACING + (int) (luck >>> 16 & CRATER_SHIFT_MASK);
        double size = SMALLEST_CRATER + (luck >>> 24 & 0xFF) % CRATER_SIZES;
        double distance = Math.hypot(x - centerX, z - centerZ) / size;
        double depth = size / CRATER_SIZE_PER_DEPTH;
        if (distance >= RIM) {
            return 0;
        }
        return distance < 1 ? depth * ((1 + RIM_HEIGHT) * distance * distance - 1) : depth * RIM_HEIGHT * (RIM - distance) / (RIM - 1);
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
    public float rain(Level level, float normal) {
        return snows ? normal : 0;
    }
}
