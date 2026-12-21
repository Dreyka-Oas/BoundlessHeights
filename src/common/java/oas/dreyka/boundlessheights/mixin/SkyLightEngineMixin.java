package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import oas.dreyka.boundlessheights.light.sky.SkyColumnWalk;
import oas.dreyka.boundlessheights.light.sky.SkyQueue;
import oas.dreyka.boundlessheights.light.sky.SkyStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Same spreading of sky light as the game, but jumps over the gaps between stored sections instead of walking them.
 * {@link SkyLightChunkMixin} lights whole chunks the same way.
 */
@Mixin(SkyLightEngine.class)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class SkyLightEngineMixin extends LightEngine implements SkyQueue {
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

    @Override
    public SkyStorage boundlessheights$layers() {
        return (SkyStorage) (Object) storage;
    }

    @Override
    public void boundlessheights$removeSource(long blockNode, boolean isTop) {
        enqueueDecrease(blockNode, isTop ? REMOVE_TOP_SKY_SOURCE_ENTRY : REMOVE_SKY_SOURCE_ENTRY);
    }

    @Override
    public void boundlessheights$addSource(long blockNode) {
        enqueueIncrease(blockNode, ADD_SKY_SOURCE_ENTRY);
    }

    @Override
    public void boundlessheights$increase(long blockNode, long entry) {
        enqueueIncrease(blockNode, entry);
    }

    /**
     * Goes through every section, as {@link #addSourcesAbove} does: those made since the sky changed are right already,
     * the others are not.
     *
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    private void removeSourcesBelow(int x, int z, int lowestSourceY, int worldBottomY) {
        if (lowestSourceY > worldBottomY) {
            new SkyColumnWalk(this, x, z).removeBelow(lowestSourceY);
        }
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    private void addSourcesAbove(int x, int z, int lowestSourceY, int worldBottomY) {
        int neighbor = Math.max(
            Math.max(getLowestSourceY(x - 1, z, Integer.MIN_VALUE), getLowestSourceY(x + 1, z, Integer.MIN_VALUE)),
            Math.max(getLowestSourceY(x, z - 1, Integer.MIN_VALUE), getLowestSourceY(x, z + 1, Integer.MIN_VALUE)));
        new SkyColumnWalk(this, x, z).addAbove(Math.max(lowestSourceY, worldBottomY), lowestSourceY, neighbor);
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    private int countEmptySectionsBelowIfAtBorder(long blockNode) {
        return SkyColumnWalk.emptySectionsBelow(boundlessheights$layers(), blockNode);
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
        int fromSectionY = SectionPos.blockToSectionCoord(BlockPos.getY(toNode));
        Direction from = direction.getOpposite();
        new SkyColumnWalk(this, x, z).eachBlockBelow(fromSectionY, fromSectionY - emptySectionsBelow, blockNode -> boundlessheights$spread(blockNode, from, level, increase));
    }

    @Unique
    private void boundlessheights$spread(long blockNode, Direction from, int level, boolean increase) {
        boundlessheights$layers().boundlessheights$setLevel(blockNode, increase ? level : 0);
        if (!increase) {
            enqueueDecrease(blockNode, LightEngine.QueueEntry.decreaseSkipOneDirection(level, from));
        } else if (level > 1) {
            enqueueIncrease(blockNode, LightEngine.QueueEntry.increaseSkipOneDirection(level, true, from));
        }
    }
}
