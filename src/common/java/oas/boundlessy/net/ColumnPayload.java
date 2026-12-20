package oas.boundlessy.net;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.boundlessy.BoundlessY;

/** True heights and sky reach of a chunk that has cubes: 256 values each, one per column of blocks. */
public record ColumnPayload(int x, int z, int[] sky, Map<Heightmap.Types, int[]> heights) implements CustomPacketPayload {
    public static final Type<ColumnPayload> TYPE = new Type<>(BoundlessY.id("column"));
    public static final StreamCodec<FriendlyByteBuf, ColumnPayload> CODEC = StreamCodec.ofMember(ColumnPayload::write, ColumnPayload::read);

    private static ColumnPayload read(FriendlyByteBuf input) {
        int x = input.readVarInt();
        int z = input.readVarInt();
        int[] sky = readValues(input);
        Map<Heightmap.Types, int[]> heights = new EnumMap<>(Heightmap.Types.class);
        for (int i = input.readVarInt(); i > 0; i--) {
            heights.put(input.readEnum(Heightmap.Types.class), readValues(input));
        }
        return new ColumnPayload(x, z, sky, heights);
    }

    private void write(FriendlyByteBuf output) {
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
    public Type<ColumnPayload> type() {
        return TYPE;
    }
}
