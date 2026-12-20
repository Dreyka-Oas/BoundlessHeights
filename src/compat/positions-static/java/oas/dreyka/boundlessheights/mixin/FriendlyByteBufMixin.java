package oas.dreyka.boundlessheights.mixin;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import oas.dreyka.boundlessheights.net.WirePositions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Positions travel with room for any distance. */
@Mixin(FriendlyByteBuf.class)
public abstract class FriendlyByteBufMixin {
    @Inject(method = "readBlockPos(Lio/netty/buffer/ByteBuf;)Lnet/minecraft/core/BlockPos;", at = @At("HEAD"), cancellable = true)
    private static void boundlessheights$readWide(ByteBuf input, CallbackInfoReturnable<BlockPos> info) {
        info.setReturnValue(WirePositions.readBlock(input));
    }

    @Inject(method = "writeBlockPos(Lio/netty/buffer/ByteBuf;Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true)
    private static void boundlessheights$writeWide(ByteBuf output, BlockPos pos, CallbackInfo info) {
        WirePositions.writeBlock(output, pos.getX(), pos.getY(), pos.getZ());
        info.cancel();
    }
}
