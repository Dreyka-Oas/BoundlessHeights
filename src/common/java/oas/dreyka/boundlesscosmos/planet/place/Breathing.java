package oas.dreyka.boundlesscosmos.planet.place;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import oas.dreyka.boundlesscosmos.compat.Game;
import oas.dreyka.boundlesscosmos.config.Settings;
import oas.dreyka.boundlesscosmos.net.Network;
import oas.dreyka.boundlesscosmos.net.message.AirMessage;
import oas.dreyka.boundlesscosmos.net.message.NightMessage;

/**
 * Players hold their breath where there is no air, then suffer; other creatures suffer at once and do not appear there
 * by themselves. The tag says which creatures need no air: a data pack may change it.
 */
public final class Breathing {
    private static final int CHECK_TICKS = 10;
    private static final int HURT_TICKS = 20;
    private static final int REFILL_SPEED = 4;
    private static final int TICKS_PER_SECOND = 20;

    private static final TagKey<EntityType<?>> AIRLESS = TagKey.create(Registries.ENTITY_TYPE, Game.id("needs_no_air"));

    private Breathing() {
    }

    /** Whether a creature of this kind could stay alive at this place. */
    public static boolean canLive(ServerLevel level, EntityType<?> type, BlockPos pos) {
        return !Settings.air().creaturesSuffocate() || airless(type) || Air.at(level, pos);
    }

    @SuppressWarnings("deprecation")
    private static boolean airless(EntityType<?> type) {
        return type.builtInRegistryHolder().is(AIRLESS);
    }

    /**
     * Called each tick, on both sides; only the server does anything.
     *
     * @param spent ticks of air already used, 0 = full lungs
     * @return the same after this tick
     */
    public static int tick(LivingEntity entity, int spent) {
        if (entity.tickCount % CHECK_TICKS != 0 || !(entity.level() instanceof ServerLevel level)) {
            return spent;
        }
        if (entity instanceof ServerPlayer player) {
            return breathe(level, player, spent);
        }
        if (isDue(entity) && !canLive(level, entity.getType(), entity.blockPosition())) {
            hurt(entity);
        }
        return 0;
    }

    private static int breathe(ServerLevel level, ServerPlayer player, int spent) {
        int capacity = Settings.air().seconds() * TICKS_PER_SECOND;
        boolean air = Air.at(level, player.blockPosition());
        Network.send(player, new NightMessage(!air && Settings.air().airlessNight()));
        boolean safe = air || player.getAbilities().invulnerable || !Settings.air().playersSuffocate();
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
        entity.hurt(entity.damageSources().generic(), Settings.air().damage());
    }
}
