package oas.dreyka.boundlessheights.net.message;

import net.minecraft.network.FriendlyByteBuf;


/** First message of a server with the mod: from now on both sides use the wide position layout. */
public record HelloMessage() implements Message {
    public static final HelloMessage INSTANCE = new HelloMessage();
    public static final MessageKind<HelloMessage> KIND = new MessageKind<>("hello", HelloMessage.class, input -> HelloMessage.INSTANCE);

    @Override
    public void write(FriendlyByteBuf output) {
    }

    @Override
    public MessageKind<HelloMessage> kind() {
        return KIND;
    }
}
