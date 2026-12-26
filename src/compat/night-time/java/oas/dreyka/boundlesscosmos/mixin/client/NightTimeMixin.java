package oas.dreyka.boundlesscosmos.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ClientLevel;
import oas.dreyka.boundlesscosmos.client.air.ClientNight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Where there is no air it is midnight for the eyes, the day and the moon staying those of the server. */
@Mixin(ClientLevel.ClientLevelData.class)
public abstract class NightTimeMixin {
    private static final long DAY = 24000;
    private static final long MIDNIGHT = 18000;

    @ModifyReturnValue(method = "getDayTime", at = @At("RETURN"))
    private long boundlesscosmos$night(long time) {
        return ClientNight.is() ? time - Math.floorMod(time, DAY) + MIDNIGHT : time;
    }
}
