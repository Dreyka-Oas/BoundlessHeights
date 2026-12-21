package oas.dreyka.boundlessheights.cube.pos;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

/** Place of a chunk as numbers, whatever the Minecraft version calls them. The key is the one of {@link ChunkPos}. */
public final class ChunkPlace {
    private ChunkPlace() {
    }

    public static int x(ChunkPos pos) {
        return SectionPos.blockToSectionCoord(pos.getMinBlockX());
    }

    public static int z(ChunkPos pos) {
        return SectionPos.blockToSectionCoord(pos.getMinBlockZ());
    }

    public static long key(ChunkPos pos) {
        return key(x(pos), z(pos));
    }

    public static long key(int x, int z) {
        return x & 0xFFFFFFFFL | (long) z << 32;
    }
}
