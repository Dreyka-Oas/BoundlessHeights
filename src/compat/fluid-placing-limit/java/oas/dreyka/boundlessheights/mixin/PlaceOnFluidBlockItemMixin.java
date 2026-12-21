package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.PlaceOnFluidBlockItem;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lily pads and the like look at the top of the world by themselves since 26.4. */
@Mixin(PlaceOnFluidBlockItem.class)
public abstract class PlaceOnFluidBlockItemMixin {
    @ModifyExpressionValue(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getMaxY()I"))
    private int boundlessheights$highest(int normal) {
        return Heights.highest(normal);
    }
}
