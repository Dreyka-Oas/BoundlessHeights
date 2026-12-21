package oas.dreyka.boundlessheights.net;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.net.message.Message;
import oas.dreyka.boundlessheights.net.message.MessageKind;

/** A message wrapped the way the game sends those of mods. */
public record MessagePayload<T extends Message>(T message) implements CustomPacketPayload {
    private static final Map<MessageKind<?>, Type<?>> TYPES = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public static <T extends Message> Type<MessagePayload<T>> typeOf(MessageKind<T> kind) {
        return (Type<MessagePayload<T>>) TYPES.computeIfAbsent(kind, key -> new Type<>(Game.id(key.name())));
    }

    public static <B extends FriendlyByteBuf, T extends Message> StreamCodec<B, MessagePayload<T>> codecOf(MessageKind<T> kind) {
        return StreamCodec.ofMember((payload, output) -> payload.message.write(output), input -> new MessagePayload<>(kind.reader().apply(input)));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return typeOf(message.kind());
    }
}
