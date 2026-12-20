package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import oas.dreyka.boundlessheights.net.WirePositions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Positions travel with room for any distance. */
@Mixin(FriendlyByteBuf.class)
public abstract class FriendlyByteBufMixin {
    @Inject(method = "readBlockPos", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$readWide(CallbackInfoReturnable<BlockPos> info) {
        info.setReturnValue(WirePositions.readBlock((FriendlyByteBuf) (Object) this));
    }

    @Inject(method = "writeBlockPos", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$writeWide(BlockPos pos, CallbackInfoReturnable<FriendlyByteBuf> info) {
        FriendlyByteBuf output = (FriendlyByteBuf) (Object) this;
        WirePositions.writeBlock(output, pos.getX(), pos.getY(), pos.getZ());
        info.setReturnValue(output);
    }
}
