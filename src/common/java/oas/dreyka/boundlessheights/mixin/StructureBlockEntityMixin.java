package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A structure block finds its corners around itself at any height. The search has its own method from 26.3 on. */
@Mixin(StructureBlockEntity.class)
public abstract class StructureBlockEntityMixin {
    @ModifyExpressionValue(method = {"detectSize", "getEnclosingBoundingBox"}, at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private static int boundlessheights$lowest(int normal, @Local(ordinal = 0) BlockPos block) {
        return Heights.lowestNear(normal, block.getY());
    }

    @ModifyExpressionValue(method = {"detectSize", "getEnclosingBoundingBox"}, at = @At(value = "INVOKE", target = Names.MAX_Y, remap = false))
    private static int boundlessheights$highest(int normal, @Local(ordinal = 0) BlockPos block) {
        return Heights.highestNear(normal, block.getY());
    }
}
