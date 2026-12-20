package oas.boundlessy.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import oas.boundlessy.BoundlessY;

/** New light of one section outside the normal height range. */
public record LightPayload(int x, int y, int z, byte[] sky, byte[] light) implements CustomPacketPayload {
    public static final Type<LightPayload> TYPE = new Type<>(BoundlessY.id("light"));
    public static final StreamCodec<FriendlyByteBuf, LightPayload> CODEC = StreamCodec.ofMember(LightPayload::write, LightPayload::new);

    private LightPayload(FriendlyByteBuf input) {
        this(input.readVarInt(), input.readVarInt(), input.readVarInt(), LayerBytes.read(input), LayerBytes.read(input));
    }

    private void write(FriendlyByteBuf output) {
        output.writeVarInt(x);
        output.writeVarInt(y);
        output.writeVarInt(z);
        LayerBytes.write(output, sky);
        LayerBytes.write(output, light);
    }

    @Override
    public Type<LightPayload> type() {
        return TYPE;
    }
}
