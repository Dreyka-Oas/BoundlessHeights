package oas.dreyka.boundlessheights.planet.place;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.net.Network;
import oas.dreyka.boundlessheights.net.message.AirMessage;

/** Players hold their breath where there is no air, then suffer; other creatures suffer at once. */
public final class Breathing {
    private static final int CHECK_TICKS = 10;
    private static final int HURT_TICKS = 20;
    private static final int REFILL_SPEED = 4;
    private static final int TICKS_PER_SECOND = 20;

    private Breathing() {
    }

    /**
     * Called each tick, on both sides; only the server does anything.
     *
     * @param spent ticks of air already used, 0 = full lungs
     * @return the same after this tick
     */
    public static int tick(LivingEntity entity, int spent) {
        if (entity.tickCount % CHECK_TICKS != 0 || !(entity.level() instanceof ServerLevel level) || entity instanceof ArmorStand) {
            return spent;
        }
        if (entity instanceof ServerPlayer player) {
            return breathe(level, player, spent);
        }
        if (Settings.creaturesSuffocate() && isDue(entity) && !Air.at(level, entity.blockPosition())) {
            hurt(entity);
        }
        return 0;
    }

    private static int breathe(ServerLevel level, ServerPlayer player, int spent) {
        int capacity = Settings.airSeconds() * TICKS_PER_SECOND;
        boolean safe = player.getAbilities().invulnerable || !Settings.playersSuffocate() || Air.at(level, player.blockPosition());
        int now = safe ? Math.max(0, spent - CHECK_TICKS * REFILL_SPEED) : Math.min(capacity, spent + CHECK_TICKS);
        if (!safe && now == capacity && isDue(player)) {
            hurt(player);
        }
        if (now > 0 || spent > 0) {
            Network.send(player, new AirMessage(capacity - now, capacity));
        }
        return now;
    }

    private static boolean isDue(LivingEntity entity) {
        return entity.tickCount % HURT_TICKS == 0;
    }

    private static void hurt(LivingEntity entity) {
        entity.hurt(entity.damageSources().generic(), Settings.airDamage());
    }
}
