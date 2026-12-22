package oas.dreyka.boundlesscosmos.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import oas.dreyka.boundlesscosmos.compat.ClientGame;
import oas.dreyka.boundlesscosmos.compat.Names;
import oas.dreyka.boundlesscosmos.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The search of visible sections stops at the edge of the grid, not at that of the normal world. */
@Mixin(targets = ClientGame.VISIBLE_SECTIONS)
public abstract class VisibleSectionsMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false), require = 0)
    private static int boundlesscosmos$lowest(int normal) {
        return Heights.lowest(normal);
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = Names.MAX_Y, remap = false), require = 0)
    private static int boundlesscosmos$highest(int normal) {
        return Heights.highest(normal);
    }
}
