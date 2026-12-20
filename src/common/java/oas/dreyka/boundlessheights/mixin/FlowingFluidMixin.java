package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import oas.dreyka.boundlessheights.cube.CubicLevel;
import oas.dreyka.boundlessheights.planet.WorldGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Seas stop at the edge of the planet: they would otherwise pour down tens of thousands of blocks, all along it. */
@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$stayOnPlanet(LevelAccessor world, BlockPos pos, BlockState state, Direction direction, FluidState fluid, CallbackInfo info) {
        if (world instanceof Level level) {
            WorldGround ground = CubicLevel.of(level).ground();
            if (ground.isSpace(pos.getX(), pos.getY(), pos.getZ())) {
                info.cancel();
            }
        }
    }
}
