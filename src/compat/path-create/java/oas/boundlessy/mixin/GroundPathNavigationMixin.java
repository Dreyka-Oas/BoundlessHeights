package oas.boundlessy.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import oas.boundlessy.compat.Names;
import oas.boundlessy.cube.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GroundPathNavigation.class)
public abstract class GroundPathNavigationMixin {
    @ModifyExpressionValue(method = "createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;", at = @At(value = "INVOKE", target = Names.MIN_Y))
    private int boundlessy$lowest(int normal, BlockPos pos, int reach) {
        return Heights.lowestNear(normal, pos.getY());
    }

    @ModifyExpressionValue(method = "createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;", at = @At(value = "INVOKE", target = Names.MAX_Y))
    private int boundlessy$highest(int normal, BlockPos pos, int reach) {
        return Heights.highestNear(normal, pos.getY());
    }
}
