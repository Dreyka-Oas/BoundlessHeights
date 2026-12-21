package oas.dreyka.boundlessheights.planet.place;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.Surroundings;
import oas.dreyka.boundlessheights.cube.CubicLevel;

/** Whether it rains or snows at a block, which is up to the planet it belongs to. */
public final class PlaceRain {
    /** Above this the game says that it rains. */
    private static final float RAINING = 0.2F;

    private PlaceRain() {
    }

    /** @param raining whether it rains in the world itself */
    public static boolean falls(Level level, BlockPos pos, boolean raining) {
        Surroundings place = Planets.at(level, pos.getX(), pos.getY(), pos.getZ());
        return place == null ? raining && underClouds(level, pos.getY()) : place.rain(level, level.getRainLevel(1)) > RAINING;
    }

    /** The clouds stay where the game draws them, however high the world goes, and the weather stays under them. */
    public static boolean underClouds(Level level, double y) {
        return y < CubicLevel.of(level).ground().sky().weatherTop();
    }
}
