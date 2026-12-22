package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import oas.dreyka.boundlessheights.planet.place.Air;
import oas.dreyka.boundlessheights.planet.place.AirBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Without air nothing is planted or lit, and what was there dies instead of growing. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateMixin {
    @ModifyReturnValue(method = "canSurvive", at = @At("RETURN"))
    private boolean boundlessheights$needsAir(boolean survives, LevelReader level, BlockPos pos) {
        return survives && (!(level instanceof ServerLevel server) || !AirBlocks.needsAir((BlockState) (Object) this) || Air.at(server, pos));
    }

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$suffocate(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo info) {
        if (AirBlocks.suffocate(level, pos, (BlockState) (Object) this)) {
            info.cancel();
        }
    }
}
