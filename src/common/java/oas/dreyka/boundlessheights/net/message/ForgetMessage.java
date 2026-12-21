package oas.dreyka.boundlessheights.net.message;

import net.minecraft.network.FriendlyByteBuf;

/** Sections of one chunk that are now too far above or below the player. */
public record ForgetMessage(int x, int z, int[] heights) implements Message {
    public static final MessageKind<ForgetMessage> KIND = new MessageKind<>("forget", ForgetMessage.class, ForgetMessage::new);

    private ForgetMessage(FriendlyByteBuf input) {
        this(input.readVarInt(), input.readVarInt(), input.readVarIntArray());
    }

    @Override
    public void write(FriendlyByteBuf output) {
        output.writeVarInt(x);
        output.writeVarInt(z);
        output.writeVarIntArray(heights);
    }

    @Override
    public MessageKind<ForgetMessage> kind() {
        return KIND;
    }
}
