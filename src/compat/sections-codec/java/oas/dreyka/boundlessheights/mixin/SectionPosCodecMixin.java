package oas.dreyka.boundlessheights.mixin;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.SectionPos;
import net.minecraft.network.codec.StreamCodec;
import oas.dreyka.boundlessheights.net.WirePositions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sections travel with room for any distance. */
@Mixin(SectionPos.class)
public abstract class SectionPosCodecMixin {
    @Shadow
    @Final
    @Mutable
    public static StreamCodec<ByteBuf, SectionPos> STREAM_CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void boundlessheights$wideCodec(CallbackInfo info) {
        STREAM_CODEC = StreamCodec.of(WirePositions::writeSection, WirePositions::readSection);
    }
}
