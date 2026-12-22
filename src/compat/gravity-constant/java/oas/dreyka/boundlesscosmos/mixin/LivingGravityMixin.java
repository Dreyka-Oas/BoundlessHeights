package oas.dreyka.boundlesscosmos.mixin;

import net.minecraft.world.entity.LivingEntity;
import oas.dreyka.boundlesscosmos.planet.place.Gravity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Players and creatures fall as fast as the planet pulls; this version writes the number in the middle of their walk. */
@Mixin(LivingEntity.class)
public abstract class LivingGravityMixin {
    @ModifyConstant(method = "travel", constant = @Constant(doubleValue = 0.08, ordinal = 0))
    private double boundlesscosmos$gravityOfPlace(double normal) {
        return normal * Gravity.of((LivingEntity) (Object) this);
    }
}
