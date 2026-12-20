package oas.dreyka.boundlessheights.mixin;

import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import oas.dreyka.boundlessheights.light.LightStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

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

    @Override
    public boolean boundlessheights$stores(long sectionNode) {
        return storingLightForSection(sectionNode);
    }

    @Override
    public int boundlessheights$level(long blockNode) {
        return getStoredLevel(blockNode);
    }

    @Override
    public void boundlessheights$setLevel(long blockNode, int level) {
        setStoredLevel(blockNode, level);
    }

    @Override
    public DataLayer boundlessheights$layer(long sectionNode) {
        return getDataLayer(sectionNode, true);
    }
}
