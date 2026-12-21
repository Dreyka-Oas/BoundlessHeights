package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.SectionPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The place of a group of changed blocks travels with room for any distance. */
@Mixin(ClientboundSectionBlocksUpdatePacket.class)
public abstract class SectionBlocksPacketMixin {
    @Shadow
    @Final
    private SectionPos sectionPos;
    @Shadow
    @Final
    private short[] positions;
    @Shadow
    @Final
    private BlockState[] states;

    /** The game reads 64 bits first: X and Z here, the height follows. */
    @ModifyExpressionValue(
        method = "<init>(Lnet/minecraft/network/FriendlyByteBuf;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/FriendlyByteBuf;readLong()J"))
    private long boundlessheights$readWide(long packed, @Local(argsOnly = true) FriendlyByteBuf input) {
        return WidePos.isVanillaWire()
            ? WidePos.fromVanillaSection(packed)
            : SectionPos.asLong((int) (packed >> 32), input.readInt(), (int) packed);
    }

    @Inject(method = "write", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$writeWide(FriendlyByteBuf output, CallbackInfo info) {
        output.writeLong((long) sectionPos.x() << 32 | sectionPos.z() & 0xFFFFFFFFL);
        output.writeInt(sectionPos.y());
        output.writeVarInt(positions.length);
        for (int i = 0; i < positions.length; i++) {
            output.writeVarLong((long) Block.getId(states[i]) << 12 | positions[i]);
        }
        info.cancel();
    }
}
