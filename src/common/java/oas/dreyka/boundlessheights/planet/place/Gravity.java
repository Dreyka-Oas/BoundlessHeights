package oas.dreyka.boundlessheights.planet.place;

import net.minecraft.world.entity.Entity;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.Surroundings;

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
