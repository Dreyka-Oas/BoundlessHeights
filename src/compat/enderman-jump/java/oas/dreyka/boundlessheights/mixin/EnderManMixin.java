package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.monster.EnderMan;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Endermen look for the ground by themselves before they jump; from 26.3 on they leave it to the jump all creatures share. */
@Mixin(EnderMan.class)
public abstract class EnderManMixin {
    @ModifyExpressionValue(method = "teleport(DDD)Z", at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private int boundlessheights$lowest(int normal, double x, double y, double z) {
        return Heights.lowestNear(normal, (int) y);
    }
}
