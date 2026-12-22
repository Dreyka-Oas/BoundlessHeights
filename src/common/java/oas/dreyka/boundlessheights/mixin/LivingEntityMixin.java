package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.height.Heights;
import oas.dreyka.boundlessheights.planet.place.Breathing;
import oas.dreyka.boundlessheights.planet.place.Heat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What walks, falls or jumps to another place finds the ground at any height, and burns where it is too hot. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Unique
    private int boundlessheights$spentAir;

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void boundlessheights$burn(CallbackInfo info) {
        Heat.tick((LivingEntity) (Object) this);
        boundlessheights$spentAir = Breathing.tick((LivingEntity) (Object) this, boundlessheights$spentAir);
    }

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
