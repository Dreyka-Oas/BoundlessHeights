package oas.dreyka.boundlessheights.mixin;

import net.minecraft.world.level.border.WorldBorder;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Until it is told otherwise, the border stands as far as positions go. */
@Mixin(WorldBorder.class)
public abstract class WorldBorderMixin {
    @ModifyConstant(method = "<init>*", constant = @Constant(intValue = 29999984))
    private int boundlessheights$furthest(int normal) {
        return WidePos.LIMIT - 16;
    }
}
