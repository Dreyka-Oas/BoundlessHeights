package oas.dreyka.boundlesscosmos.mixin.client;

import com.mojang.blaze3d.audio.Channel;
import net.minecraft.world.phys.Vec3;
import oas.dreyka.boundlesscosmos.client.SoundOrigin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Music and menu sounds are placed from the player already; all others from {@link SoundOrigin}. */
@Mixin(Channel.class)
public abstract class ChannelMixin {
    @Unique
    private Vec3 boundlesscosmos$place = Vec3.ZERO;
    @Unique
    private boolean boundlesscosmos$isRelative;

    @Shadow
    public abstract void setSelfPosition(Vec3 place);

    @ModifyVariable(method = "setSelfPosition", at = @At("HEAD"), argsOnly = true)
    private Vec3 boundlesscosmos$placeNear(Vec3 place) {
        boundlesscosmos$place = place;
        return boundlesscosmos$isRelative ? place : SoundOrigin.fromOrigin(place);
    }

    /** The game gives the place first, then says what it is counted from. */
    @Inject(method = "setRelative", at = @At("TAIL"))
    private void boundlesscosmos$placeAgain(boolean relative, CallbackInfo info) {
        if (relative != boundlesscosmos$isRelative) {
            boundlesscosmos$isRelative = relative;
            setSelfPosition(boundlesscosmos$place);
        }
    }
}
