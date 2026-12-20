package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The game gets colder with height: without a stop, all water far above would turn to ice, even over a desert. */
@Mixin(Biome.class)
public abstract class BiomeMixin {
    /** Top of the normal overworld: higher places keep its climate. */
    @Unique
    private static final int BOUNDLESSHEIGHTS$COLDEST_HEIGHT = 320;

    @ModifyVariable(method = "getHeightAdjustedTemperature", at = @At("HEAD"), argsOnly = true)
    private BlockPos boundlessheights$stopCooling(BlockPos pos) {
        return pos.getY() > BOUNDLESSHEIGHTS$COLDEST_HEIGHT ? pos.atY(BOUNDLESSHEIGHTS$COLDEST_HEIGHT) : pos;
    }
}
