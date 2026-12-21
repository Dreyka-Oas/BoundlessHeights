package oas.dreyka.boundlessheights.planet.place;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.Surroundings;

/** Sets fire to whoever comes to a place too hot to live in. */
public final class Heat {
    private static final int CHECK_TICKS = 10;
    private static final int BURNING_TICKS = 60;

    private Heat() {
    }

    /** Called each tick, on both sides; only the server lights anything. */
    public static void tick(LivingEntity entity) {
        if (entity.tickCount % CHECK_TICKS != 0 || !(entity.level() instanceof ServerLevel) || entity.fireImmune()
            || entity.getRemainingFireTicks() >= BURNING_TICKS || entity instanceof Player player && player.getAbilities().invulnerable) {
            return;
        }
        Surroundings place = Planets.at(entity.level(), entity.getBlockX(), entity.getBlockY(), entity.getBlockZ());
        if (place != null && place.burns()) {
            entity.setRemainingFireTicks(BURNING_TICKS);
        }
    }
}
