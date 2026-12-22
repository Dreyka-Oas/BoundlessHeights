package oas.dreyka.boundlessheights.net.message;

import net.minecraft.network.FriendlyByteBuf;

/** How much air the player has left, in ticks, out of how much. */
public record AirMessage(int left, int capacity) implements Message {
    public static final MessageKind<AirMessage> KIND = new MessageKind<>("air", AirMessage.class, AirMessage::new);

    private AirMessage(FriendlyByteBuf input) {
        this(input.readVarInt(), input.readVarInt());
    }

    @Override
    public void write(FriendlyByteBuf output) {
        output.writeVarInt(left);
        output.writeVarInt(capacity);
    }

    @Override
    public MessageKind<AirMessage> kind() {
        return KIND;
    }
}
