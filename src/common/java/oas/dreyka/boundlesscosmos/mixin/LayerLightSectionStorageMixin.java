package oas.dreyka.boundlesscosmos.mixin;

import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import oas.dreyka.boundlesscosmos.light.LightStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Lets the light of the cubes read and write the game's own light layers. */
@Mixin(LayerLightSectionStorage.class)
public abstract class LayerLightSectionStorageMixin implements LightStorage {
    @Shadow
    protected abstract boolean storingLightForSection(long sectionNode);

    @Shadow
    protected abstract int getStoredLevel(long blockNode);

    @Shadow
    protected abstract void setStoredLevel(long blockNode, int level);

    @Shadow
    protected abstract DataLayer getDataLayer(long sectionNode, boolean updating);

    @Shadow
    protected abstract DataLayer getDataLayerToWrite(long sectionNode);

    @Shadow
    protected abstract void setLightEnabled(long zeroNode, boolean enabled);

    @Override
    public boolean boundlesscosmos$stores(long sectionNode) {
        return storingLightForSection(sectionNode);
    }

    @Override
    public int boundlesscosmos$level(long blockNode) {
        return getStoredLevel(blockNode);
    }

    @Override
    public void boundlesscosmos$setLevel(long blockNode, int level) {
        setStoredLevel(blockNode, level);
    }

    @Override
    public DataLayer boundlesscosmos$layer(long sectionNode) {
        return getDataLayer(sectionNode, true);
    }

    @Override
    public DataLayer boundlesscosmos$layerToWrite(long sectionNode) {
        return getDataLayerToWrite(sectionNode);
    }

    @Override
    public void boundlesscosmos$enable(long zeroNode, boolean enabled) {
        setLightEnabled(zeroNode, enabled);
    }
}
