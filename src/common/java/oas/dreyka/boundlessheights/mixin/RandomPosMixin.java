package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.util.RandomPos;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A creature looking for a free place above solid ground must not climb through kilometres of rock. */
@Mixin(RandomPos.class)
public abstract class RandomPosMixin {
    @ModifyVariable(method = {"moveUpOutOfSolid", "moveUpToAboveSolid"}, at = @At("HEAD"), argsOnly = true, ordinal = 0, name = "maxY")
    private static int boundlessheights$highest(int maxY, BlockPos pos) {
        return Math.min(Heights.highestNear(maxY, pos.getY()), pos.getY() + Heights.FAR);
    }
}
