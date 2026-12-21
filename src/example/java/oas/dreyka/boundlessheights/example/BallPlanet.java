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

    private final Ground ground;
    private final Climate climate;

    private record Ground(BlockState rock, BlockState surface) {
    }

    private record Climate(ResourceKey<Biome> biome, double gravity, float rain) {
    }

    private BallPlanet(String id, Sphere sphere, Ground ground, Climate climate) {
        super(id, sphere, 0, AIR);
        this.ground = ground;
        this.climate = climate;
    }

    public static void registerAll() {
        Planets.register(new BallPlanet("example:moon", new Sphere(50_400, 2_000, 0, 120),
            new Ground(Blocks.ANDESITE.defaultBlockState(), Blocks.GRAVEL.defaultBlockState()), new Climate(Biomes.DESERT, 0.16, 0)));
        Planets.register(new BallPlanet("example:snowball", new Sphere(50_400, 100, 800, 40),
            new Ground(Blocks.PACKED_ICE.defaultBlockState(), Blocks.SNOW_BLOCK.defaultBlockState()), new Climate(Biomes.SNOWY_PLAINS, 0.25, 1)));
    }

    @Override
    public BlockState rock() {
        return ground.rock();
    }

    @Override
    protected BlockState block(int blockX, int blockY, int blockZ, int depth) {
        return depth < CRUST ? ground.surface() : ground.rock();
    }

    @Override
    public ResourceKey<Biome> biome(int blockX, int blockY, int blockZ) {
        return climate.biome();
    }

    @Override
    public double gravity() {
        return climate.gravity();
    }

    @Override
    public float rain(Level level, float normal) {
        return climate.rain();
    }
}
