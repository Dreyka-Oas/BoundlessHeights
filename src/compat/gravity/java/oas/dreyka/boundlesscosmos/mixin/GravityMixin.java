package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import oas.dreyka.boundlesscosmos.planet.place.Gravity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Everything that falls asks here how fast. */
@Mixin(Entity.class)
public abstract class GravityMixin {
    @ModifyReturnValue(method = "getGravity", at = @At("RETURN"))
    private double boundlesscosmos$gravityOfPlace(double normal) {
        return normal == 0 ? normal : normal * Gravity.of((Entity) (Object) this);
    }
}
