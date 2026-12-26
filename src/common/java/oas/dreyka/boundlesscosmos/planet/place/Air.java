package oas.dreyka.boundlesscosmos.planet.place;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlesscosmos.api.Planets;
import oas.dreyka.boundlesscosmos.api.Surroundings;
import oas.dreyka.boundlesscosmos.config.Settings;

/** Whether there is air at a block: up to a height on the ground of the world itself, elsewhere as the place says. */
public final class Air {
    private Air() {
    }

    public static boolean at(Level level, BlockPos pos) {
        if (!Settings.air().matters()) {
            return true;
        }
        Surroundings place = Planets.at(level, pos.getX(), pos.getY(), pos.getZ());
        return place == null ? pos.getY() < Settings.air().top() : place.air();
    }
}
