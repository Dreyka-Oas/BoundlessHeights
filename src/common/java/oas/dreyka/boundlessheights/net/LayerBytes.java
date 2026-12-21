package oas.dreyka.boundlessheights.net;

import java.util.Arrays;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.chunk.DataLayer;

/** The light of one section on the wire: nothing, one value for all, or the 2048 bytes of the game. */
public final class LayerBytes {
    private static final byte[] NONE = {};

    private LayerBytes() {
    }

    /** Copies the light so it can leave the world thread. An empty array = no light stored. */
    public static byte[] copy(DataLayer layer) {
        if (layer == null) {
            return NONE;
        }
        if (layer.isEmpty()) {
            return new byte[] {0};
        }
        if (layer.isDefinitelyFilledWith(15)) {
            return new byte[] {15};
        }
        byte[] data = layer.getData();
        for (byte value : data) {
            if (value != data[0]) {
                return data.clone();
            }
        }
        return (data[0] & 15) == (data[0] >> 4 & 15) ? new byte[] {(byte) (data[0] & 15)} : data.clone();
    }

    public static DataLayer restore(byte[] bytes) {
        if (bytes.length == 0) {
            return null;
        }
        if (bytes.length > 1) {
            return new DataLayer(bytes);
        }
        if (bytes[0] == 0) {
            return new DataLayer();
        }
        byte[] data = new byte[DataLayer.SIZE];
        Arrays.fill(data, (byte) (bytes[0] | bytes[0] << 4));
        return new DataLayer(data);
    }

    public static void write(FriendlyByteBuf output, byte[] bytes) {
        output.writeByteArray(bytes);
    }

    public static byte[] read(FriendlyByteBuf input) {
        return input.readByteArray(DataLayer.SIZE);
    }
}
