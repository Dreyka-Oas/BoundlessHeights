package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import oas.dreyka.boundlesscosmos.compat.Names;
import oas.dreyka.boundlesscosmos.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Creatures look for their way in an area as high as the cubes around them. */
@Mixin(GroundPathNavigation.class)
public abstract class GroundPathNavigationMixin {
    @ModifyExpressionValue(method = "createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;", at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private int boundlesscosmos$lowest(int normal, BlockPos pos, int reach) {
        return Heights.lowestNear(normal, pos.getY());
    }

    @ModifyExpressionValue(method = "createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;", at = @At(value = "INVOKE", target = Names.MAX_Y, remap = false))
    private int boundlesscosmos$highest(int normal, BlockPos pos, int reach) {
        return Heights.highestNear(normal, pos.getY());
    }
}
