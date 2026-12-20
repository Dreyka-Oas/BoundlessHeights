package oas.boundlessy.mixin;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import oas.boundlessy.cube.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the game's own position layout when the server does not have the mod. */
@Mixin(FriendlyByteBuf.class)
public abstract class FriendlyByteBufMixin {
    @Inject(method = "readBlockPos(Lio/netty/buffer/ByteBuf;)Lnet/minecraft/core/BlockPos;", at = @At("HEAD"), cancellable = true)
    private static void boundlessy$readVanilla(ByteBuf input, CallbackInfoReturnable<BlockPos> info) {
        if (WidePos.isVanillaWire()) {
            long packed = input.readLong();
            info.setReturnValue(new BlockPos(WidePos.vanillaX(packed), WidePos.vanillaY(packed), WidePos.vanillaZ(packed)));
        }
    }

    @Inject(method = "writeBlockPos(Lio/netty/buffer/ByteBuf;Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true)
    private static void boundlessy$writeVanilla(ByteBuf output, BlockPos pos, CallbackInfo info) {
        if (WidePos.isVanillaWire()) {
            output.writeLong(WidePos.packVanilla(pos.getX(), pos.getY(), pos.getZ()));
            info.cancel();
        }
    }
}
