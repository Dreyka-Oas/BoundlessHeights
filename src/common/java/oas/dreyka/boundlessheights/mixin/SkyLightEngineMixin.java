package oas.dreyka.boundlessheights.mixin;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import oas.dreyka.boundlessheights.cube.ChunkPlace;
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

    @Shadow
    @Final
    private ChunkSkyLightSources emptyChunkSources;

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

    @Shadow
    private ChunkSkyLightSources getChunkSources(int chunkX, int chunkZ) {
        throw new AssertionError();
    }

    @Unique
    private SkyStorage boundlessheights$storage() {
        return (SkyStorage) (Object) storage;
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
                        break;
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
                        break;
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

    @Unique
    private ChunkSkyLightSources boundlessheights$sources(int chunkX, int chunkZ) {
        return Objects.requireNonNullElse(getChunkSources(chunkX, chunkZ), emptyChunkSources);
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Override
    @Overwrite
    public void setLightEnabled(ChunkPos pos, boolean enable) {
        super.setLightEnabled(pos, enable);
        if (!enable) {
            return;
        }
        SkyStorage layers = boundlessheights$storage();
        int chunkX = ChunkPlace.x(pos);
        int chunkZ = ChunkPlace.z(pos);
        long column = SectionPos.getZeroNode(chunkX, chunkZ);
        int lowestOpen = SectionPos.blockToSectionCoord(boundlessheights$sources(chunkX, chunkZ).getHighestLowestSourceY() - 1) + 1;
        for (int sectionY = layers.boundlessheights$nextBelow(column, Integer.MAX_VALUE); sectionY >= lowestOpen && sectionY != ColumnLayers.NONE_BELOW; sectionY = layers.boundlessheights$nextBelow(column, sectionY)) {
            DataLayer layer = layers.boundlessheights$layerToWrite(SectionPos.asLong(chunkX, sectionY, chunkZ));
            if (layer != null && layer.isEmpty()) {
                layer.fill(15);
            }
        }
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Override
    @Overwrite
    public void propagateLightSources(ChunkPos pos) {
        SkyStorage layers = boundlessheights$storage();
        int chunkX = ChunkPlace.x(pos);
        int chunkZ = ChunkPlace.z(pos);
        long column = SectionPos.getZeroNode(chunkX, chunkZ);
        layers.boundlessheights$enable(column, true);
        ChunkSkyLightSources sources = boundlessheights$sources(chunkX, chunkZ);
        ChunkSkyLightSources north = boundlessheights$sources(chunkX, chunkZ - 1);
        ChunkSkyLightSources south = boundlessheights$sources(chunkX, chunkZ + 1);
        ChunkSkyLightSources west = boundlessheights$sources(chunkX - 1, chunkZ);
        ChunkSkyLightSources east = boundlessheights$sources(chunkX + 1, chunkZ);
        boolean open = true;
        for (int sectionY = layers.boundlessheights$nextBelow(column, Integer.MAX_VALUE); open && sectionY != ColumnLayers.NONE_BELOW; sectionY = layers.boundlessheights$nextBelow(column, sectionY)) {
            DataLayer layer = layers.boundlessheights$layerToWrite(SectionPos.asLong(chunkX, sectionY, chunkZ));
            if (layer == null) {
                continue;
            }
            int bottom = SectionPos.sectionToBlockCoord(sectionY);
            open = false;
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    int edge = sources.getLowestSourceY(x, z);
                    if (edge <= bottom + 15) {
                        boundlessheights$light(layer, chunkX, chunkZ, x, z, bottom, edge,
                            z == 0 ? north.getLowestSourceY(x, 15) : sources.getLowestSourceY(x, z - 1),
                            z == 15 ? south.getLowestSourceY(x, 0) : sources.getLowestSourceY(x, z + 1),
                            x == 0 ? west.getLowestSourceY(15, z) : sources.getLowestSourceY(x - 1, z),
                            x == 15 ? east.getLowestSourceY(0, z) : sources.getLowestSourceY(x + 1, z));
                        open |= edge < bottom;
                    }
                }
            }
        }
    }

    /** Fills one column of a section with sky light down to its edge, and spreads it where a neighbour is darker. */
    @Unique
    private void boundlessheights$light(DataLayer layer, int chunkX, int chunkZ, int x, int z, int bottom, int edge, int north, int south, int west, int east) {
        int highestNeighbor = Math.max(Math.max(north, south), Math.max(west, east));
        for (int y = bottom + 15; y >= Math.max(bottom, edge); y--) {
            layer.set(x, SectionPos.sectionRelative(y), z, 15);
            if (y == edge || y < highestNeighbor) {
                long blockNode = BlockPos.asLong(SectionPos.sectionToBlockCoord(chunkX, x), y, SectionPos.sectionToBlockCoord(chunkZ, z));
                enqueueIncrease(blockNode, LightEngine.QueueEntry.increaseSkySourceInDirections(y == edge, y < north, y < south, y < west, y < east));
            }
        }
    }
}
