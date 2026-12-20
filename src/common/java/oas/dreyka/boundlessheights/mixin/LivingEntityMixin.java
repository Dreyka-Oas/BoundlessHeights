package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** Chorus fruit and endermen look for the ground under the place they jump to. */
    @ModifyExpressionValue(method = "randomTeleport*", at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private int boundlessheights$lowestToTeleport(int normal, double x, double y, double z) {
        return Heights.lowestNear(normal, (int) y);
    }

    @ModifyExpressionValue(method = {"travelInAir", "travel"}, at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private int boundlessheights$lowestToFall(int normal) {
        return Heights.lowest(normal);
    }
}
