package oas.dreyka.boundlessheights.net.message;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.levelgen.Heightmap;

/** True heights and sky reach of a chunk that has cubes: 256 values each, one per column of blocks. */
public record ColumnMessage(int x, int z, int[] sky, Map<Heightmap.Types, int[]> heights) implements Message {
    public static final MessageKind<ColumnMessage> KIND = new MessageKind<>("column", ColumnMessage.class, ColumnMessage::read);

    private static ColumnMessage read(FriendlyByteBuf input) {
        int x = input.readVarInt();
        int z = input.readVarInt();
        int[] sky = readValues(input);
        Map<Heightmap.Types, int[]> heights = new EnumMap<>(Heightmap.Types.class);
        for (int i = input.readVarInt(); i > 0; i--) {
            heights.put(input.readEnum(Heightmap.Types.class), readValues(input));
        }
        return new ColumnMessage(x, z, sky, heights);
    }

    @Override
    public void write(FriendlyByteBuf output) {
        output.writeVarInt(x);
        output.writeVarInt(z);
        writeValues(output, sky);
        output.writeVarInt(heights.size());
        heights.forEach((type, values) -> {
            output.writeEnum(type);
            writeValues(output, values);
        });
    }

    private static void writeValues(FriendlyByteBuf output, int[] values) {
        int previous = 0;
        for (int value : values) {
            int step = value - previous;
            output.writeVarInt(step << 1 ^ step >> 31);
            previous = value;
        }
    }

    /** Neighbours are close to each other, so only the difference is sent, small numbers first. */
    private static int[] readValues(FriendlyByteBuf input) {
        int[] values = new int[256];
        int previous = 0;
        for (int i = 0; i < values.length; i++) {
            int step = input.readVarInt();
            previous += step >>> 1 ^ -(step & 1);
            values[i] = previous;
        }
        return values;
    }

    @Override
    public MessageKind<ColumnMessage> kind() {
        return KIND;
    }
}
