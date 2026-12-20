package oas.boundlessy.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import oas.boundlessy.BoundlessY;

/** Sections of one chunk that are now too far above or below the player. */
public record ForgetPayload(int x, int z, int[] heights) implements CustomPacketPayload {
    public static final Type<ForgetPayload> TYPE = new Type<>(BoundlessY.id("forget"));
    public static final StreamCodec<FriendlyByteBuf, ForgetPayload> CODEC = StreamCodec.ofMember(ForgetPayload::write, ForgetPayload::new);

    private ForgetPayload(FriendlyByteBuf input) {
        this(input.readVarInt(), input.readVarInt(), input.readVarIntArray());
    }

    private void write(FriendlyByteBuf output) {
        output.writeVarInt(x);
        output.writeVarInt(z);
        output.writeVarIntArray(heights);
    }

    @Override
    public Type<ForgetPayload> type() {
        return TYPE;
    }
}
