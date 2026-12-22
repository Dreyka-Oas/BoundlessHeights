package oas.dreyka.boundlesscosmos.mixin;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.DataLayerStorageMap;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import net.minecraft.world.level.lighting.SkyLightSectionStorage;
import oas.dreyka.boundlesscosmos.light.ColumnLayers;
import oas.dreyka.boundlesscosmos.light.NewLayer;
import oas.dreyka.boundlesscosmos.light.sky.SkyStorage;
import oas.dreyka.boundlesscosmos.light.sky.WideSky;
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
    private final ColumnLayers boundlesscosmos$layers = new ColumnLayers();
    @Unique
    private final LongOpenHashSet boundlesscosmos$made = new LongOpenHashSet();

    private SkyLightSectionStorageMixin() {
        super(null, null, null);
    }

    @Shadow
    private static DataLayer repeatFirstLayer(DataLayer data) {
        throw new AssertionError();
    }

    @Override
    public int boundlesscosmos$nextAbove(long zeroNode, int sectionY) {
        return boundlesscosmos$layers.above(zeroNode, sectionY);
    }

    @Override
    public int boundlesscosmos$nextBelow(long zeroNode, int sectionY) {
        return boundlesscosmos$layers.below(zeroNode, sectionY);
    }

    @Override
    public int boundlesscosmos$bottom() {
        return ((SkyDataLayerStorageMapAccessor) (Object) updatingSectionData).boundlesscosmos$lowest();
    }

    @Override
    public long[] boundlesscosmos$takeMade() {
        long[] made = boundlesscosmos$made.toLongArray();
        boundlesscosmos$made.clear();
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
        int top = heights.boundlesscosmos$tops().get(zeroNode);
        boolean above = top == heights.boundlesscosmos$lowest() || sectionY >= top;
        DataLayer layer = above ? null : sections.getLayer(sectionNode);
        if (layer == null) {
            int[] edges = WideSky.edgesAt(chunkSource, zeroNode);
            int edge = edges == null ? Integer.MIN_VALUE : edges[(BlockPos.getX(blockNode) & 15) + (BlockPos.getZ(blockNode) & 15) * 16];
            boolean open = BlockPos.getY(blockNode) >= edge;
            if (above || edges != null && open) {
                return open && !(updating && !lightOnInSection(sectionNode)) ? 15 : 0;
            }
            blockNode = BlockPos.getFlatIndex(blockNode);
            while (layer == null) {
                sectionY = boundlesscosmos$layers.above(zeroNode, sectionY);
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
    private void boundlesscosmos$rememberNode(long sectionNode, CallbackInfo info) {
        boundlesscosmos$layers.add(SectionPos.getZeroNode(sectionNode), SectionPos.y(sectionNode));
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Overwrite
    protected void onNodeRemoved(long sectionNode) {
        long zeroNode = SectionPos.getZeroNode(sectionNode);
        int y = SectionPos.y(sectionNode);
        boundlesscosmos$layers.remove(zeroNode, y);
        var tops = ((SkyDataLayerStorageMapAccessor) (Object) updatingSectionData).boundlesscosmos$tops();
        if (tops.get(zeroNode) == y + 1) {
            int next = boundlesscosmos$layers.below(zeroNode, y, sectionY -> storingLightForSection(SectionPos.asLong(SectionPos.x(sectionNode), sectionY, SectionPos.z(sectionNode))));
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
        while (above == null && (sectionY = boundlesscosmos$layers.above(zeroNode, sectionY)) != ColumnLayers.NONE_ABOVE) {
            above = getDataLayer(SectionPos.asLong(SectionPos.x(sectionNode), sectionY, SectionPos.z(sectionNode)), true);
        }
        if (above == null && !lightOnInSection(sectionNode)) {
            return new DataLayer();
        }
        int[] edges = WideSky.edgesAt(chunkSource, zeroNode);
        if (edges == null) {
            return above == null ? new DataLayer(15) : repeatFirstLayer(above);
        }
        boundlesscosmos$made.add(sectionNode);
        return NewLayer.under(edges, SectionPos.sectionToBlockCoord(SectionPos.y(sectionNode)), above, SectionPos.sectionToBlockCoord(sectionY));
    }}
