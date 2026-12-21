package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Creatures look for their way in an area as high as the cubes around them. */
@Mixin(GroundPathNavigation.class)
public abstract class GroundPathNavigationMixin {
    @ModifyExpressionValue(method = "findSurfacePosition", at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private int boundlessheights$lowest(int normal, LevelChunk chunk, BlockPos pos, int reach) {
        return Heights.lowestNear(normal, pos.getY());
    }

    @ModifyExpressionValue(method = "findSurfacePosition", at = @At(value = "INVOKE", target = Names.MAX_Y, remap = false))
    private int boundlessheights$highest(int normal, LevelChunk chunk, BlockPos pos, int reach) {
        return Heights.highestNear(normal, pos.getY());
    }
}
