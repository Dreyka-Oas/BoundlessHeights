package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.DataLayerStorageMap;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import net.minecraft.world.level.lighting.SkyLightSectionStorage;
import oas.dreyka.boundlessheights.light.ColumnLayers;
import oas.dreyka.boundlessheights.light.SkyStorage;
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
        if (top == heights.boundlessheights$lowest() || sectionY >= top) {
            return updating && !lightOnInSection(sectionNode) ? 0 : 15;
        }
        DataLayer layer = sections.getLayer(sectionNode);
        if (layer == null) {
            blockNode = BlockPos.getFlatIndex(blockNode);
            while (layer == null) {
                sectionY = boundlessheights$layers.above(zeroNode, sectionY);
                if (sectionY >= top) {
                    return 15;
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
        while ((sectionY = boundlessheights$layers.above(zeroNode, sectionY)) != ColumnLayers.NONE_ABOVE) {
            DataLayer above = getDataLayer(SectionPos.asLong(SectionPos.x(sectionNode), sectionY, SectionPos.z(sectionNode)), true);
            if (above != null) {
                return repeatFirstLayer(above);
            }
        }
        return lightOnInSection(sectionNode) ? new DataLayer(15) : new DataLayer();
    }
}
