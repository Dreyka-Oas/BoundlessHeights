package oas.boundlessy.server;

import java.util.Map;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.boundlessy.cube.CubeColumn;
import oas.boundlessy.cube.WideHeightmap;

/**
 * The part of a column that must be known as soon as its chunk is loaded, before any cube is: which cubes exist, and
 * the heights and sky reach that depend on them. Kept inside the game's own chunk file, so both always match.
 */
public final class ColumnIndex {
    /** Name of the mod's part in the chunk file. */
    public static final String KEY = "boundlessy";

    private ColumnIndex() {
    }

    /** Null when the chunk is like any other and the game's own data is enough. */
    public static CompoundTag write(CubeColumn column) {
        int[] sky = column.sky();
        if (sky == null || column.stored().isEmpty() && !reachesBelow(column, sky)) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("cubes", column.stored().toIntArray());
        tag.putIntArray("sky", sky.clone());
        CompoundTag heights = new CompoundTag();
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            int[] values = ((WideHeightmap) entry.getValue()).boundlessy$wide();
            if (values != null) {
                heights.putIntArray(entry.getKey().getSerializationKey(), values.clone());
            }
        }
        tag.put("heights", heights);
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
        for (int sectionY : tag.getIntArray("cubes").orElse(new int[0])) {
            column.stored().add(sectionY);
        }
        int[] sky = tag.getIntArray("sky").orElse(null);
        if (sky == null || sky.length != 256) {
            return;
        }
        column.widen();
        column.setSky(sky);
        CompoundTag heights = tag.getCompoundOrEmpty("heights");
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            heights.getIntArray(entry.getKey().getSerializationKey())
                .filter(values -> values.length == 256)
                .ifPresent(((WideHeightmap) entry.getValue())::boundlessy$setWide);
        }
    }
}
