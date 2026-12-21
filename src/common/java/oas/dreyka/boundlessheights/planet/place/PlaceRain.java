package oas.dreyka.boundlessheights.planet.place;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.Surroundings;

/** Whether it rains or snows at a block, which is up to the planet it belongs to. */
public final class PlaceRain {
    /** Above this the game says that it rains. */
    private static final float RAINING = 0.2F;

    private PlaceRain() {
    }

    /** @param raining whether it rains in the world itself */
    public static boolean falls(Level level, BlockPos pos, boolean raining) {
        Surroundings place = Planets.at(level, pos.getX(), pos.getY(), pos.getZ());
        return place == null ? raining : place.rain(level, level.getRainLevel(1)) > RAINING;
    }
}
