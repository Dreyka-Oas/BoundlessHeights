package oas.dreyka.boundlesscosmos.net.message;

import net.minecraft.network.FriendlyByteBuf;

/** Whether the player is where there is no air: the sky is then the one of the night. */
public record NightMessage(boolean night) implements Message {
    public static final MessageKind<NightMessage> KIND = new MessageKind<>("night", NightMessage.class, NightMessage::new);

    private NightMessage(FriendlyByteBuf input) {
        this(input.readBoolean());
    }

    @Override
    public void write(FriendlyByteBuf output) {
        output.writeBoolean(night);
    }

    @Override
    public MessageKind<NightMessage> kind() {
        return KIND;
    }
}
