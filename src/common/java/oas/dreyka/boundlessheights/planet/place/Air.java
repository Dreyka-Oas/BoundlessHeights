package oas.dreyka.boundlessheights.planet.place;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.Surroundings;
import oas.dreyka.boundlessheights.config.Settings;

/** Whether there is air at a block: up to a height on the ground of the world itself, elsewhere as the place says. */
public final class Air {
    private Air() {
    }

    public static boolean at(Level level, BlockPos pos) {
        if (!Settings.airMatters()) {
            return true;
        }
        Surroundings place = Planets.at(level, pos.getX(), pos.getY(), pos.getZ());
        return place == null ? pos.getY() < Settings.airTop() : place.air();
    }
}
