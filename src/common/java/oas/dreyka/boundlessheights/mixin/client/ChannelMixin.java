package oas.dreyka.boundlessheights.mixin.client;

import com.mojang.blaze3d.audio.Channel;
import net.minecraft.world.phys.Vec3;
import oas.dreyka.boundlessheights.client.SoundOrigin;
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
    private Vec3 boundlessheights$place = Vec3.ZERO;
    @Unique
    private boolean boundlessheights$isRelative;

    @Shadow
    public abstract void setSelfPosition(Vec3 place);

    @ModifyVariable(method = "setSelfPosition", at = @At("HEAD"), argsOnly = true)
    private Vec3 boundlessheights$placeNear(Vec3 place) {
        boundlessheights$place = place;
        return boundlessheights$isRelative ? place : SoundOrigin.fromOrigin(place);
    }

    /** The game gives the place first, then says what it is counted from. */
    @Inject(method = "setRelative", at = @At("TAIL"))
    private void boundlessheights$placeAgain(boolean relative, CallbackInfo info) {
        if (relative != boundlessheights$isRelative) {
            boundlessheights$isRelative = relative;
            setSelfPosition(boundlessheights$place);
        }
    }
}
