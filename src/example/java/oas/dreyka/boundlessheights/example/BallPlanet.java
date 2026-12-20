package oas.dreyka.boundlessheights.example;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.RoundPlanet;

/** Two round planets for the tests, which also show how a mod makes its own. Never part of the published jar. */
public final class BallPlanet extends RoundPlanet {
    private static final int AIR = 48;
    private static final int CRUST = 3;

    private final BlockState rock;
    private final BlockState surface;
    private final ResourceKey<Biome> biome;
    private final double gravity;
    private final float rain;

    private BallPlanet(String id, int x, int y, int z, int radius, BlockState rock, BlockState surface, ResourceKey<Biome> biome, double gravity, float rain) {
        super(id, x, y, z, radius, 0, AIR);
        this.rock = rock;
        this.surface = surface;
        this.biome = biome;
        this.gravity = gravity;
        this.rain = rain;
    }

    public static void registerAll() {
        Planets.register(new BallPlanet("example:moon", 50_400, 2_000, 0, 120,
            Blocks.ANDESITE.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Biomes.DESERT, 0.16, 0));
        Planets.register(new BallPlanet("example:snowball", 50_400, 100, 800, 40,
            Blocks.PACKED_ICE.defaultBlockState(), Blocks.SNOW_BLOCK.defaultBlockState(), Biomes.SNOWY_PLAINS, 0.25, 1));
    }

    @Override
    public BlockState rock() {
        return rock;
    }

    @Override
    protected BlockState block(int blockX, int blockY, int blockZ, int depth) {
        return depth < CRUST ? surface : rock;
    }

    @Override
    public ResourceKey<Biome> biome(int blockX, int blockY, int blockZ) {
        return biome;
    }

    @Override
    public double gravity() {
        return gravity;
    }

    @Override
    public float rain(Level level, float normal) {
        return rain;
    }
}
