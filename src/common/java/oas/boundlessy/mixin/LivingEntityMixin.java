package oas.boundlessy.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import oas.boundlessy.cube.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** Chorus fruit and endermen look for the ground under the place they jump to. */
    @ModifyExpressionValue(method = "randomTeleport*", at = @At(value = "INVOKE", target = "getMinY()I"))
    private int boundlessy$lowestToTeleport(int normal, double x, double y, double z) {
        return Heights.lowestNear(normal, (int) y);
    }

    @ModifyExpressionValue(method = "travelInAir", at = @At(value = "INVOKE", target = "getMinY()I"))
    private int boundlessy$lowestToFall(int normal) {
        return Heights.lowest(normal);
    }
}
