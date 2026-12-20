package oas.boundlessy.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import oas.boundlessy.cube.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** After death the player is moved up until it is out of the blocks, at any height. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @ModifyExpressionValue(method = "resetPos", at = @At(value = "INVOKE", target = "getMinY()I"))
    private int boundlessy$lowest(int normal) {
        return Heights.lowest(normal);
    }

    @ModifyExpressionValue(method = "resetPos", at = @At(value = "INVOKE", target = "getMaxY()I"))
    private int boundlessy$highest(int normal) {
        return Heights.highestNear(normal, ((Entity) (Object) this).getBlockY());
    }
}
