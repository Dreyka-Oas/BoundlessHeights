package oas.boundlessy.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import oas.boundlessy.cube.Heights;
import oas.boundlessy.cube.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chorus fruit eaten at any height stays around that height. */
@Mixin(TeleportRandomlyConsumeEffect.class)
public abstract class TeleportRandomlyMixin {
    @ModifyExpressionValue(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getMinY()I"))
    private int boundlessy$lowest(int normal) {
        return Heights.lowest(normal);
    }

    @ModifyExpressionValue(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getLogicalHeight()I"))
    private int boundlessy$height(int normal) {
        return WidePos.isVanillaWire() ? normal : 2 * WidePos.LIMIT;
    }
}
