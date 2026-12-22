package oas.dreyka.boundlesscosmos.planet.place;

import net.minecraft.world.entity.Entity;
import oas.dreyka.boundlesscosmos.api.Planets;
import oas.dreyka.boundlesscosmos.api.Surroundings;

/** How strongly each place pulls things down. */
public final class Gravity {
    private Gravity() {
    }

    /** 1 = as in the normal game. */
    public static double of(Entity entity) {
        Surroundings place = Planets.at(entity.level(), entity.getBlockX(), entity.getBlockY(), entity.getBlockZ());
        return place == null ? 1 : place.gravity();
    }
}
