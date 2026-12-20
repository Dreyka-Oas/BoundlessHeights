package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.Heights;
import oas.dreyka.boundlessheights.cube.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chorus fruit eaten at any height stays around that height. */
@Mixin(targets = Game.CHORUS_JUMP)
public abstract class TeleportRandomlyMixin {
    @ModifyExpressionValue(method = Game.CHORUS_JUMP_METHOD, at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private int boundlessheights$lowest(int normal) {
        return Heights.lowest(normal);
    }

    @ModifyExpressionValue(method = Game.CHORUS_JUMP_METHOD, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getLogicalHeight()I"))
    private int boundlessheights$height(int normal) {
        return WidePos.isVanillaWire() ? normal : 2 * WidePos.LIMIT;
    }
}
