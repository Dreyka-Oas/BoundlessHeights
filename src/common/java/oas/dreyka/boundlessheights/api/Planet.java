package oas.dreyka.boundlessheights.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * A planet floating in a world, reached by travelling to it. Register it with {@link Planets#register}.
 *
 * <p>Put planets beside one another rather than on top of one another: light falls straight down, so one hides the sky
 * from what is under it, however far. Within the normal heights of the world, a planet only exists outside the one the
 * world itself is.
 */
public interface Planet extends Surroundings {
    /** Name of the planet, with the id of your mod first: {@code "mymod:mars"}. */
    String id();

    /** The world it floats in. */
    default ResourceKey<Level> dimension() {
        return Level.OVERWORLD;
    }

    /** Everything that belongs to the planet, its air included: biomes, weather and gravity apply in there. */
    PlanetBox box();

    /** What it is made of. */
    PlanetGround ground();
}
