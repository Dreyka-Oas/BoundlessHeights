package oas.dreyka.boundlessheights.storage;

import java.util.Map;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.scan.WideHeightmap;

/**
 * The part of a column that must be known as soon as its chunk is loaded, before any cube is: which cubes exist, and
 * the heights and sky reach that depend on them. Kept inside the game's own chunk file, so both always match;
 * {@link CubeStore} has a copy of the list for the day that file loses it.
 */
public final class ColumnIndex {
    /** Name of the mod's part in the chunk file. */
    public static final String KEY = "boundlessheights";
    private static final String SKY = "sky";
    private static final String CUBES = "cubes";
    private static final String HEIGHTS = "heights";

    private ColumnIndex() {
    }

    /** Null when the chunk is like any other and the game's own data is enough. */
    public static CompoundTag write(CubeColumn column) {
        int[] sky = column.sky();
        if (sky == null || column.stored().isEmpty() && !reachesBelow(column, sky)) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        tag.putIntArray(CUBES, column.stored().toIntArray());
        tag.putIntArray(SKY, sky.clone());
        CompoundTag heights = new CompoundTag();
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            int[] values = ((WideHeightmap) entry.getValue()).boundlessheights$wide();
            if (values != null) {
                heights.putIntArray(entry.getKey().getSerializationKey(), values.clone());
            }
        }
        tag.put(HEIGHTS, heights);
        return tag;
    }

    private static boolean reachesBelow(CubeColumn column, int[] sky) {
        int bottom = SectionPos.sectionToBlockCoord(column.world().minSection());
        for (int edge : sky) {
            if (edge != Integer.MIN_VALUE && edge < bottom) {
                return true;
            }
        }
        return false;
    }

    public static void read(CubeColumn column, CompoundTag tag) {
        if (tag.get(CUBES) instanceof IntArrayTag cubes) {
            for (int sectionY : cubes.getAsIntArray()) {
                column.stored().add(sectionY);
            }
        }
        int[] sky = columns(tag, SKY);
        if (sky == null) {
            return;
        }
        column.widen();
        column.setSky(sky);
        if (tag.get(HEIGHTS) instanceof CompoundTag heights) {
            for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
                int[] values = columns(heights, entry.getKey().getSerializationKey());
                if (values != null) {
                    ((WideHeightmap) entry.getValue()).boundlessheights$setWide(values);
                }
            }
        }
    }

    /** One value per column of blocks, or null when the file holds anything else. */
    private static int[] columns(CompoundTag tag, String name) {
        return tag.get(name) instanceof IntArrayTag values && values.getAsIntArray().length == 256 ? values.getAsIntArray() : null;
    }
}
