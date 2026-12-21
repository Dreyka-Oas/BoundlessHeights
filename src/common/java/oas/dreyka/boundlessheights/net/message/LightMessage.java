package oas.dreyka.boundlessheights.net.message;

import net.minecraft.network.FriendlyByteBuf;
import oas.dreyka.boundlessheights.net.LayerBytes;

/** New light of one section outside the normal height range. */
public record LightMessage(int x, int y, int z, byte[] sky, byte[] light) implements Message {
    public static final MessageKind<LightMessage> KIND = new MessageKind<>("light", LightMessage.class, LightMessage::new);

    private LightMessage(FriendlyByteBuf input) {
        this(input.readVarInt(), input.readVarInt(), input.readVarInt(), LayerBytes.read(input), LayerBytes.read(input));
    }

    @Override
    public void write(FriendlyByteBuf output) {
        output.writeVarInt(x);
        output.writeVarInt(y);
        output.writeVarInt(z);
        LayerBytes.write(output, sky);
        LayerBytes.write(output, light);
    }

    @Override
    public MessageKind<LightMessage> kind() {
        return KIND;
    }
}
