package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.blockscan.BlockScanUtils;
import net.minecraft.world.level.blockscan.FilteredSectionCache;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Block searches go section by section; the cubes answer through the chunk's own list. */
@Mixin({BlockScanUtils.class, FilteredSectionCache.class})
public abstract class BlockScanMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "getMinY()I"), require = 0)
    private static int boundlessheights$lowest(int normal) {
        return Heights.lowest(normal);
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "getMaxY()I"), require = 0)
    private static int boundlessheights$highest(int normal) {
        return Heights.highest(normal);
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "getMinSectionY()I"), require = 0)
    private static int boundlessheights$lowestSection(int normal) {
        return Heights.lowest(normal << 4) >> 4;
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "getMaxSectionY()I"), require = 0)
    private static int boundlessheights$highestSection(int normal) {
        return Heights.highest(normal << 4) >> 4;
    }
}
