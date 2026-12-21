package oas.dreyka.boundlessheights.light.sky;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.DataLayer;
import oas.dreyka.boundlessheights.light.ColumnLayers;

/** Sky light set on the stored sections of a whole chunk at once, as the chunk gets its light. */
public final class SkyChunkLight {
    private static final int FULL = 15;
    private static final int COLUMNS = 256;

    private final SkyQueue engine;
    private final SkyEdges sky;

    public SkyChunkLight(SkyQueue engine, SkyEdges sky) {
        this.engine = engine;
        this.sky = sky;
    }

    /** Fills with full light the empty stored sections that lie wholly in the open sky. */
    public static void fillOpen(SkyStorage layers, int chunkX, int chunkZ, int lowestOpen) {
        long column = SectionPos.getZeroNode(chunkX, chunkZ);
        for (int sectionY = layers.boundlessheights$nextBelow(column, Integer.MAX_VALUE); sectionY >= lowestOpen && sectionY != ColumnLayers.NONE_BELOW; sectionY = layers.boundlessheights$nextBelow(column, sectionY)) {
            DataLayer layer = layers.boundlessheights$layerToWrite(SectionPos.asLong(chunkX, sectionY, chunkZ));
            if (layer != null && layer.isEmpty()) {
                layer.fill(FULL);
            }
        }
    }

    /** Lights the stored sections of a chunk whose light is on from the top down, until one of them lies wholly under the sky edges. */
    public void lightDown(int chunkX, int chunkZ) {
        SkyStorage layers = engine.boundlessheights$layers();
        long column = SectionPos.getZeroNode(chunkX, chunkZ);
        boolean open = true;
        for (int sectionY = layers.boundlessheights$nextBelow(column, Integer.MAX_VALUE); open && sectionY != ColumnLayers.NONE_BELOW; sectionY = layers.boundlessheights$nextBelow(column, sectionY)) {
            DataLayer layer = layers.boundlessheights$layerToWrite(SectionPos.asLong(chunkX, sectionY, chunkZ));
            if (layer == null) {
                continue;
            }
            int bottom = SectionPos.sectionToBlockCoord(sectionY);
            open = false;
            for (int index = 0; index < COLUMNS; index++) {
                int edge = sky.at(index & 15, index >> 4);
                if (edge <= bottom + FULL) {
                    light(layer, SectionPos.of(chunkX, sectionY, chunkZ), index);
                    open |= edge < bottom;
                }
            }
        }
    }

    /** Fills one column of a section with sky light down to its edge, and spreads it where a neighbour is darker. */
    private void light(DataLayer layer, SectionPos section, int index) {
        int x = index & 15;
        int z = index >> 4;
        for (int y = section.maxBlockY(); y >= Math.max(section.minBlockY(), sky.at(x, z)); y--) {
            layer.set(x, SectionPos.sectionRelative(y), z, FULL);
            long spread = sky.spreadFrom(x, y, z);
            if (spread != 0) {
                engine.boundlessheights$increase(BlockPos.asLong(section.minBlockX() + x, y, section.minBlockZ() + z), spread);
            }
        }
    }
}
