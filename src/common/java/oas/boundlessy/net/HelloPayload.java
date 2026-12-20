package oas.boundlessy.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import oas.boundlessy.BoundlessY;

/** First message of a server with the mod: from now on both sides use the wide position layout. */
public record HelloPayload() implements CustomPacketPayload {
    public static final Type<HelloPayload> TYPE = new Type<>(BoundlessY.id("hello"));
    public static final HelloPayload INSTANCE = new HelloPayload();
    public static final StreamCodec<ByteBuf, HelloPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<HelloPayload> type() {
        return TYPE;
    }
}
