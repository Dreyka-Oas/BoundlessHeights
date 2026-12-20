package oas.boundlessy.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import oas.boundlessy.cube.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the game's own position layout when the server does not have the mod. */
@Mixin(FriendlyByteBuf.class)
public abstract class FriendlyByteBufMixin {
    @Inject(method = "readBlockPos", at = @At("HEAD"), cancellable = true)
    private void boundlessy$readVanilla(CallbackInfoReturnable<BlockPos> info) {
        if (WidePos.isVanillaWire()) {
            long packed = ((FriendlyByteBuf) (Object) this).readLong();
            info.setReturnValue(new BlockPos(WidePos.vanillaX(packed), WidePos.vanillaY(packed), WidePos.vanillaZ(packed)));
        }
    }

    @Inject(method = "writeBlockPos", at = @At("HEAD"), cancellable = true)
    private void boundlessy$writeVanilla(BlockPos pos, CallbackInfoReturnable<FriendlyByteBuf> info) {
        if (WidePos.isVanillaWire()) {
            FriendlyByteBuf output = (FriendlyByteBuf) (Object) this;
            output.writeLong(WidePos.packVanilla(pos.getX(), pos.getY(), pos.getZ()));
            info.setReturnValue(output);
        }
    }
}
