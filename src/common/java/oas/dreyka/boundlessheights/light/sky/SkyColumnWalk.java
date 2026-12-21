package oas.dreyka.boundlessheights.light.sky;

import java.util.function.LongConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import oas.dreyka.boundlessheights.light.ColumnLayers;

/** One column of blocks walked by the sky light engine, jumping over the gaps between stored sections. */
public final class SkyColumnWalk {
    private static final int FULL = 15;

    private final SkyQueue engine;
    private final SkyStorage layers;
    private final int x;
    private final int z;
    private final int sectionX;
    private final int sectionZ;
    private final long column;

    public SkyColumnWalk(SkyQueue engine, int x, int z) {
        this.engine = engine;
        this.layers = engine.boundlessheights$layers();
        this.x = x;
        this.z = z;
        this.sectionX = SectionPos.blockToSectionCoord(x);
        this.sectionZ = SectionPos.blockToSectionCoord(z);
        this.column = SectionPos.getZeroNode(sectionX, sectionZ);
    }

    /** Darkens the full sky light under the old lowest source, down to the first block that is not full. */
    public void removeBelow(int lowestSourceY) {
        int startY = lowestSourceY - 1;
        for (int sectionY = SectionPos.blockToSectionCoord(startY); sectionY != ColumnLayers.NONE_BELOW; sectionY = layers.boundlessheights$nextBelow(column, sectionY)) {
            if (!layers.boundlessheights$stores(SectionPos.asLong(sectionX, sectionY, sectionZ))) {
                continue;
            }
            int bottom = SectionPos.sectionToBlockCoord(sectionY);
            for (int y = Math.min(bottom + FULL, startY); y >= bottom; y--) {
                long blockNode = BlockPos.asLong(x, y, z);
                if (layers.boundlessheights$level(blockNode) != FULL) {
                    break;
                }
                layers.boundlessheights$setLevel(blockNode, 0);
                engine.boundlessheights$removeSource(blockNode, y == startY);
            }
        }
    }

    /** Fills with full sky light from the new lowest source up; spreads it where a neighbour column is lower. */
    public void addAbove(int startY, int lowestSourceY, int neighbor) {
        for (int sectionY = SectionPos.blockToSectionCoord(startY); sectionY != ColumnLayers.NONE_ABOVE; sectionY = layers.boundlessheights$nextAbove(column, sectionY)) {
            if (!layers.boundlessheights$stores(SectionPos.asLong(sectionX, sectionY, sectionZ))) {
                continue;
            }
            int bottom = SectionPos.sectionToBlockCoord(sectionY);
            for (int y = Math.max(bottom, startY); y <= bottom + FULL; y++) {
                long blockNode = BlockPos.asLong(x, y, z);
                if (layers.boundlessheights$level(blockNode) == FULL) {
                    break;
                }
                layers.boundlessheights$setLevel(blockNode, FULL);
                if (y < neighbor || y == lowestSourceY) {
                    engine.boundlessheights$addSource(blockNode);
                }
            }
        }
    }

    /** Runs the action on every block of the stored sections under the given one, down to the lowest given, top first. */
    public void eachBlockBelow(int fromSectionY, int lowestSectionY, LongConsumer action) {
        for (int sectionY = layers.boundlessheights$nextBelow(column, fromSectionY); sectionY >= lowestSectionY && sectionY != ColumnLayers.NONE_BELOW; sectionY = layers.boundlessheights$nextBelow(column, sectionY)) {
            if (!layers.boundlessheights$stores(SectionPos.asLong(sectionX, sectionY, sectionZ))) {
                continue;
            }
            int bottom = SectionPos.sectionToBlockCoord(sectionY);
            for (int y = bottom + FULL; y >= bottom; y--) {
                action.accept(BlockPos.asLong(x, y, z));
            }
        }
    }

    /** How many sections under this block hold no light, when the block lies at the bottom edge of its section. */
    public static int emptySectionsBelow(SkyStorage layers, long blockNode) {
        int y = BlockPos.getY(blockNode);
        if (SectionPos.sectionRelative(y) != 0) {
            return 0;
        }
        int x = BlockPos.getX(blockNode);
        int z = BlockPos.getZ(blockNode);
        int localX = SectionPos.sectionRelative(x);
        int localZ = SectionPos.sectionRelative(z);
        if (localX != 0 && localX != 15 && localZ != 0 && localZ != 15) {
            return 0;
        }
        int sectionY = SectionPos.blockToSectionCoord(y);
        int below = layers.boundlessheights$nextBelow(SectionPos.getZeroNode(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z)), sectionY);
        return Math.max(0, below == ColumnLayers.NONE_BELOW ? sectionY - layers.boundlessheights$bottom() : sectionY - below - 1);
    }
}
