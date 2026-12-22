package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import oas.dreyka.boundlesscosmos.compat.Names;
import oas.dreyka.boundlesscosmos.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fireballs go on above the normal top of the world. */
@Mixin(AbstractHurtingProjectile.class)
public abstract class AbstractHurtingProjectileMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = Names.MAX_Y, remap = false))
    private int boundlesscosmos$highest(int normal) {
        return Heights.highest(normal);
    }
}
