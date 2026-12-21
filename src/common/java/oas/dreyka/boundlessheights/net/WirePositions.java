package oas.dreyka.boundlessheights.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import oas.dreyka.boundlessheights.cube.pos.WidePos;

/**
 * Positions as they travel between the server and the players. Packed positions mean nothing outside the running game
 * (see {@link oas.dreyka.boundlessheights.cube.pos.Zones}), so each axis is sent as its own number, small ones being short.
 * A server without the mod still gets and sends the game's own layout.
 */
public final class WirePositions {
    private WirePositions() {
    }

    public static BlockPos readBlock(ByteBuf input) {
        if (WidePos.isVanillaWire()) {
            long packed = input.readLong();
            return new BlockPos(WidePos.vanillaX(packed), WidePos.vanillaY(packed), WidePos.vanillaZ(packed));
        }
        return new BlockPos(readNumber(input), readNumber(input), readNumber(input));
    }

    public static void writeBlock(ByteBuf output, int x, int y, int z) {
        if (WidePos.isVanillaWire()) {
            output.writeLong(WidePos.packVanilla(x, y, z));
        } else {
            writeNumber(output, x);
            writeNumber(output, y);
            writeNumber(output, z);
        }
    }

    public static SectionPos readSection(ByteBuf input) {
        return WidePos.isVanillaWire()
            ? SectionPos.of(WidePos.fromVanillaSection(input.readLong()))
            : SectionPos.of(readNumber(input), readNumber(input), readNumber(input));
    }

    /** Only servers send sections, and a server with the mod always uses the mod's way. */
    public static void writeSection(ByteBuf output, SectionPos section) {
        writeNumber(output, section.x());
        writeNumber(output, section.y());
        writeNumber(output, section.z());
    }

    private static void writeNumber(ByteBuf output, int value) {
        int rest = value << 1 ^ value >> 31;
        while ((rest & ~127) != 0) {
            output.writeByte(rest & 127 | 128);
            rest >>>= 7;
        }
        output.writeByte(rest);
    }

    private static int readNumber(ByteBuf input) {
        int value = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            byte part = input.readByte();
            value |= (part & 127) << shift;
            if (part >= 0) {
                return value >>> 1 ^ -(value & 1);
            }
        }
        throw new IllegalArgumentException("Position number too long");
    }
}
