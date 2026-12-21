package oas.dreyka.boundlessheights.mixin;

import net.minecraft.world.entity.LivingEntity;
import oas.dreyka.boundlessheights.planet.place.Gravity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A fall hurts as much as the planet pulls. */
@Mixin(LivingEntity.class)
public abstract class FallDamageMixin {
    @ModifyVariable(method = "calculateFallDamage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float boundlessheights$lighterFall(float distance) {
        return (float) (distance * Gravity.of((LivingEntity) (Object) this));
    }
}
