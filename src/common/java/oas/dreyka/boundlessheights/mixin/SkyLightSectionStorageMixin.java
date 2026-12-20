package oas.dreyka.boundlessheights.mixin;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.lighting.DataLayerStorageMap;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import net.minecraft.world.level.lighting.SkyLightSectionStorage;
import oas.dreyka.boundlessheights.light.ColumnLayers;
import oas.dreyka.boundlessheights.light.SkyStorage;
import oas.dreyka.boundlessheights.light.WideSky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Same rules as the game, but jumps over the gaps between stored sections instead of walking them. */
@Mixin(SkyLightSectionStorage.class)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class SkyLightSectionStorageMixin extends LayerLightSectionStorage implements SkyStorage {
    @Unique
    private final ColumnLayers boundlessheights$layers = new ColumnLayers();
    @Unique
    private final LongOpenHashSet boundlessheights$made = new LongOpenHashSet();

    private SkyLightSectionStorageMixin() {
        super(null, null, null);
    }

    @Shadow
    private static DataLayer repeatFirstLayer(DataLayer data) {
        throw new AssertionError();
    }

    @Override
    public int boundlessheights$nextAbove(long zeroNode, int sectionY) {
        return boundlessheights$layers.above(zeroNode, sectionY);
    }

    @Override
    public int boundlessheights$nextBelow(long zeroNode, int sectionY) {
        return boundlessheights$layers.below(zeroNode, sectionY);
    }

    @Override
    public int boundlessheights$bottom() {
        return ((SkyDataLayerStorageMapAccessor) (Object) updatingSectionData).boundlessheights$lowest();
    }

    @Override
    public long[] boundlessheights$takeMade() {
        long[] made = boundlessheights$made.toLongArray();
        boundlessheights$made.clear();
        return made;
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    protected int getLightValue(long blockNode, boolean updating) {
        long sectionNode = SectionPos.blockToSection(blockNode);
        int sectionY = SectionPos.y(sectionNode);
        long zeroNode = SectionPos.getZeroNode(sectionNode);
        DataLayerStorageMap sections = updating ? updatingSectionData : visibleSectionData;
        SkyDataLayerStorageMapAccessor heights = (SkyDataLayerStorageMapAccessor) (Object) sections;
        int top = heights.boundlessheights$tops().get(zeroNode);
        boolean above = top == heights.boundlessheights$lowest() || sectionY >= top;
        DataLayer layer = above ? null : sections.getLayer(sectionNode);
        if (layer == null) {
            int[] edges = boundlessheights$edges(zeroNode);
            int edge = edges == null ? Integer.MIN_VALUE : edges[(BlockPos.getX(blockNode) & 15) + (BlockPos.getZ(blockNode) & 15) * 16];
            boolean open = BlockPos.getY(blockNode) >= edge;
            if (above || edges != null && open) {
                return open && !(updating && !lightOnInSection(sectionNode)) ? 15 : 0;
            }
            blockNode = BlockPos.getFlatIndex(blockNode);
            while (layer == null) {
                sectionY = boundlessheights$layers.above(zeroNode, sectionY);
                // Nothing stored up to the open sky, or something not loaded in between: a planet, a roof.
                if (sectionY >= top || edges != null && SectionPos.sectionToBlockCoord(sectionY) >= edge) {
                    return edges == null ? 15 : 0;
                }
                layer = sections.getLayer(SectionPos.asLong(SectionPos.x(sectionNode), sectionY, SectionPos.z(sectionNode)));
            }
        }
        return layer.get(
            SectionPos.sectionRelative(BlockPos.getX(blockNode)),
            SectionPos.sectionRelative(BlockPos.getY(blockNode)),
            SectionPos.sectionRelative(BlockPos.getZ(blockNode)));
    }

    @Inject(method = "onNodeAdded", at = @At("HEAD"))
    private void boundlessheights$rememberNode(long sectionNode, CallbackInfo info) {
        boundlessheights$layers.add(SectionPos.getZeroNode(sectionNode), SectionPos.y(sectionNode));
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    protected void onNodeRemoved(long sectionNode) {
        long zeroNode = SectionPos.getZeroNode(sectionNode);
        int y = SectionPos.y(sectionNode);
        boundlessheights$layers.remove(zeroNode, y);
        var tops = ((SkyDataLayerStorageMapAccessor) (Object) updatingSectionData).boundlessheights$tops();
        if (tops.get(zeroNode) == y + 1) {
            int next = boundlessheights$layers.below(zeroNode, y);
            while (next != ColumnLayers.NONE_BELOW
                && !storingLightForSection(SectionPos.asLong(SectionPos.x(sectionNode), next, SectionPos.z(sectionNode)))) {
                next = boundlessheights$layers.below(zeroNode, next);
            }
            if (next != ColumnLayers.NONE_BELOW) {
                tops.put(zeroNode, next + 1);
            } else {
                tops.remove(zeroNode);
            }
        }
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    protected DataLayer createDataLayer(long sectionNode) {
        DataLayer queued = (DataLayer) queuedSections.get(sectionNode);
        if (queued != null) {
            return queued;
        }
        long zeroNode = SectionPos.getZeroNode(sectionNode);
        int sectionY = SectionPos.y(sectionNode);
        DataLayer above = null;
        while (above == null && (sectionY = boundlessheights$layers.above(zeroNode, sectionY)) != ColumnLayers.NONE_ABOVE) {
            above = getDataLayer(SectionPos.asLong(SectionPos.x(sectionNode), sectionY, SectionPos.z(sectionNode)), true);
        }
        if (above == null && !lightOnInSection(sectionNode)) {
            return new DataLayer();
        }
        int[] edges = boundlessheights$edges(zeroNode);
        if (edges == null) {
            return above == null ? new DataLayer(15) : repeatFirstLayer(above);
        }
        boundlessheights$made.add(sectionNode);
        return boundlessheights$layerUnder(edges, SectionPos.sectionToBlockCoord(SectionPos.y(sectionNode)), above, SectionPos.sectionToBlockCoord(sectionY));
    }

    /** Light of a section nobody lit yet: full over the edge of the open sky, under it what comes from the next layer above. */
    @Unique
    private static DataLayer boundlessheights$layerUnder(int[] edges, int bottom, DataLayer above, int aboveBottom) {
        int highest = Integer.MIN_VALUE;
        for (int edge : edges) {
            highest = Math.max(highest, edge);
        }
        if (highest <= bottom) {
            return new DataLayer(15);
        }
        DataLayer layer = new DataLayer();
        for (int index = 0; index < 256; index++) {
            int x = index & 15;
            int z = index >> 4;
            int under = above == null || aboveBottom >= edges[index] ? 0 : above.get(x, 0, z);
            for (int y = 0; y < 16; y++) {
                int level = bottom + y >= edges[index] ? 15 : under;
                if (level > 0) {
                    layer.set(x, y, z, level);
                }
            }
        }
        return layer;
    }

    @Unique
    private int[] boundlessheights$edges(long zeroNode) {
        LightChunk chunk = chunkSource.getChunkForLighting(SectionPos.x(zeroNode), SectionPos.z(zeroNode));
        return chunk == null ? null : ((WideSky) chunk.getSkyLightSources()).boundlessheights$edges();
    }
}
