package oas.dreyka.boundlesscosmos.planet.sky;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import oas.dreyka.boundlesscosmos.api.RoundPlanet;

/** What the sun and the moon have in common: no air, the pull and the snow of the settings. */
abstract class SkyBall extends RoundPlanet {
    private final double gravity;
    private final boolean snows;

    SkyBall(String id, SkyPlan.Ball ball, int highestRelief, int air) {
        super(id, new Sphere(ball.x(), ball.y(), ball.z(), ball.radius()), highestRelief, air);
        gravity = SkyPlan.fraction(ball.gravity());
        snows = ball.snows();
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
