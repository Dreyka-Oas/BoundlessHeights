package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Walking creatures look for the ground under them, at any height. */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin extends NodeEvaluator {
    @ModifyExpressionValue(
        method = {"getStart", "tryFindFirstNonWaterBelow", "tryFindFirstGroundNodeBelow"},
        at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private int boundlessheights$lowestUnderMob(int normal) {
        return Heights.lowestNear(normal, mob.getBlockY());
    }

    @ModifyExpressionValue(
        method = "getPathTypeStatic(Lnet/minecraft/world/level/pathfinder/PathfindingContext;Lnet/minecraft/core/BlockPos$MutableBlockPos;)Lnet/minecraft/world/level/pathfinder/PathType;",
        at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private static int boundlessheights$lowest(int normal) {
        return Heights.lowest(normal);
    }
}
