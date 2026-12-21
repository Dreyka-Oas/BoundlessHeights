package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fireballs go on above the normal top of the world. */
@Mixin(AbstractHurtingProjectile.class)
public abstract class AbstractHurtingProjectileMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = Names.MAX_Y, remap = false))
    private int boundlessheights$highest(int normal) {
        return Heights.highest(normal);
    }
}
