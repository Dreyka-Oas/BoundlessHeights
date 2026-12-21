package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import oas.dreyka.boundlessheights.planet.place.Gravity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Players and creatures fall as fast as the planet pulls; Forge keeps the number in an attribute. */
@Mixin(LivingEntity.class)
public abstract class LivingGravityMixin {
    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D", ordinal = 0))
    private double boundlessheights$gravityOfPlace(double normal) {
        return normal * Gravity.of((LivingEntity) (Object) this);
    }
}
