package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import oas.dreyka.boundlessheights.light.ColumnLayers;
import oas.dreyka.boundlessheights.light.SkyStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Same spreading of sky light as the game, but jumps over the gaps between stored sections instead of walking them. */
@Mixin(SkyLightEngine.class)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class SkyLightEngineMixin extends LightEngine {
    @Shadow
    @Final
    private static long REMOVE_TOP_SKY_SOURCE_ENTRY;
    @Shadow
    @Final
    private static long REMOVE_SKY_SOURCE_ENTRY;
    @Shadow
    @Final
    private static long ADD_SKY_SOURCE_ENTRY;

    private SkyLightEngineMixin() {
        super(null, null);
    }

    @Shadow
    private int getLowestSourceY(int x, int z, int defaultValue) {
        throw new AssertionError();
    }

    @Shadow
    private static boolean crossedSectionEdge(Direction direction, int x, int z) {
        throw new AssertionError();
    }

    @Unique
    private SkyStorage boundlessheights$storage() {
        return (SkyStorage) (Object) storage;
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    private void removeSourcesBelow(int x, int z, int lowestSourceY, int worldBottomY) {
        if (lowestSourceY <= worldBottomY) {
            return;
        }
        SkyStorage layers = boundlessheights$storage();
        int sectionX = SectionPos.blockToSectionCoord(x);
        int sectionZ = SectionPos.blockToSectionCoord(z);
        long column = SectionPos.getZeroNode(sectionX, sectionZ);
        int startY = lowestSourceY - 1;
        for (int sectionY = SectionPos.blockToSectionCoord(startY); sectionY != ColumnLayers.NONE_BELOW; sectionY = layers.boundlessheights$nextBelow(column, sectionY)) {
            if (layers.boundlessheights$stores(SectionPos.asLong(sectionX, sectionY, sectionZ))) {
                int bottom = SectionPos.sectionToBlockCoord(sectionY);
                for (int y = Math.min(bottom + 15, startY); y >= bottom; y--) {
                    long blockNode = BlockPos.asLong(x, y, z);
                    if (layers.boundlessheights$level(blockNode) != 15) {
                        return;
                    }
                    layers.boundlessheights$setLevel(blockNode, 0);
                    enqueueDecrease(blockNode, y == startY ? REMOVE_TOP_SKY_SOURCE_ENTRY : REMOVE_SKY_SOURCE_ENTRY);
                }
            }
        }
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    private void addSourcesAbove(int x, int z, int lowestSourceY, int worldBottomY) {
        SkyStorage layers = boundlessheights$storage();
        int sectionX = SectionPos.blockToSectionCoord(x);
        int sectionZ = SectionPos.blockToSectionCoord(z);
        long column = SectionPos.getZeroNode(sectionX, sectionZ);
        int neighbor = Math.max(
            Math.max(getLowestSourceY(x - 1, z, Integer.MIN_VALUE), getLowestSourceY(x + 1, z, Integer.MIN_VALUE)),
            Math.max(getLowestSourceY(x, z - 1, Integer.MIN_VALUE), getLowestSourceY(x, z + 1, Integer.MIN_VALUE)));
        int startY = Math.max(lowestSourceY, worldBottomY);
        for (int sectionY = SectionPos.blockToSectionCoord(startY); sectionY != ColumnLayers.NONE_ABOVE; sectionY = layers.boundlessheights$nextAbove(column, sectionY)) {
            if (layers.boundlessheights$stores(SectionPos.asLong(sectionX, sectionY, sectionZ))) {
                int bottom = SectionPos.sectionToBlockCoord(sectionY);
                for (int y = Math.max(bottom, startY); y <= bottom + 15; y++) {
                    long blockNode = BlockPos.asLong(x, y, z);
                    if (layers.boundlessheights$level(blockNode) == 15) {
                        return;
                    }
                    layers.boundlessheights$setLevel(blockNode, 15);
                    if (y < neighbor || y == lowestSourceY) {
                        enqueueIncrease(blockNode, ADD_SKY_SOURCE_ENTRY);
                    }
                }
            }
        }
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    private int countEmptySectionsBelowIfAtBorder(long blockNode) {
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
        SkyStorage layers = boundlessheights$storage();
        int sectionY = SectionPos.blockToSectionCoord(y);
        int below = layers.boundlessheights$nextBelow(SectionPos.getZeroNode(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z)), sectionY);
        return Math.max(0, below == ColumnLayers.NONE_BELOW ? sectionY - layers.boundlessheights$bottom() : sectionY - below - 1);
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    private void propagateFromEmptySections(long toNode, Direction direction, int level, boolean increase, int emptySectionsBelow) {
        if (emptySectionsBelow == 0) {
            return;
        }
        int x = BlockPos.getX(toNode);
        int z = BlockPos.getZ(toNode);
        if (!crossedSectionEdge(direction, SectionPos.sectionRelative(x), SectionPos.sectionRelative(z))) {
            return;
        }
        SkyStorage layers = boundlessheights$storage();
        int sectionX = SectionPos.blockToSectionCoord(x);
        int sectionZ = SectionPos.blockToSectionCoord(z);
        long column = SectionPos.getZeroNode(sectionX, sectionZ);
        int fromSectionY = SectionPos.blockToSectionCoord(BlockPos.getY(toNode));
        int lowest = fromSectionY - emptySectionsBelow;
        for (int sectionY = layers.boundlessheights$nextBelow(column, fromSectionY); sectionY >= lowest && sectionY != ColumnLayers.NONE_BELOW; sectionY = layers.boundlessheights$nextBelow(column, sectionY)) {
            if (layers.boundlessheights$stores(SectionPos.asLong(sectionX, sectionY, sectionZ))) {
                int bottom = SectionPos.sectionToBlockCoord(sectionY);
                for (int y = bottom + 15; y >= bottom; y--) {
                    boundlessheights$spread(BlockPos.asLong(x, y, z), direction.getOpposite(), level, increase);
                }
            }
        }
    }

    @Unique
    private void boundlessheights$spread(long blockNode, Direction from, int level, boolean increase) {
        boundlessheights$storage().boundlessheights$setLevel(blockNode, increase ? level : 0);
        if (!increase) {
            enqueueDecrease(blockNode, LightEngine.QueueEntry.decreaseSkipOneDirection(level, from));
        } else if (level > 1) {
            enqueueIncrease(blockNode, LightEngine.QueueEntry.increaseSkipOneDirection(level, true, from));
        }
    }
}
