package oas.boundlessy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import oas.boundlessy.cube.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chorus fruit eaten at any height stays around that height. */
@Mixin(TeleportRandomlyConsumeEffect.class)
public abstract class TeleportRandomlyMixin {
    @WrapOperation(method = "apply", at = @At(value = "INVOKE", target = "Ljava/lang/Math;clamp(DDD)D"))
    private double boundlessy$keepHeight(double y, double lowest, double highest, Operation<Double> clamp) {
        return WidePos.isVanillaWire() ? clamp.call(y, lowest, highest) : y;
    }
}
