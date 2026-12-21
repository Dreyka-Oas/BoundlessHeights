package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Chorus fruit eaten at any height stays around that height. */
@Mixin(targets = Game.CHORUS_JUMP)
public abstract class TeleportRandomlyMixin {
    /** Half of the height left to the game to pick from; far more than it ever jumps. */
    @Unique
    private static final int BOUNDLESSHEIGHTS$REACH = 1000;

    @ModifyExpressionValue(method = Game.CHORUS_JUMP_METHOD, at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private int boundlessheights$lowest(int normal, @Local(argsOnly = true) LivingEntity eater) {
        return WidePos.isVanillaWire() ? normal : eater.getBlockY() - BOUNDLESSHEIGHTS$REACH;
    }

    @ModifyExpressionValue(method = Game.CHORUS_JUMP_METHOD, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getLogicalHeight()I"))
    private int boundlessheights$height(int normal) {
        return WidePos.isVanillaWire() ? normal : 2 * BOUNDLESSHEIGHTS$REACH;
    }
}
