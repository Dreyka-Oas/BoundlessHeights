package oas.dreyka.boundlessheights.mixin;

import oas.dreyka.boundlessheights.cube.pos.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The largest border of the game, the one every world starts with, means "no border". */
@Mixin(targets = "net.minecraft.world.level.border.WorldBorder$StaticBorderExtent")
public abstract class WorldBorderSizeMixin {
    @Unique
    private static final double BOUNDLESSHEIGHTS$LARGEST = 59999968;

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static double boundlessheights$noBorder(double size) {
        return size >= BOUNDLESSHEIGHTS$LARGEST ? 2.0 * WidePos.LIMIT : size;
    }
}
