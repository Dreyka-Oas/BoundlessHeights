package oas.dreyka.boundlessheights.mixin;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Opens the heights the game's sky light keeps for each column. */
@Mixin(targets = "net.minecraft.world.level.lighting.SkyLightSectionStorage$SkyDataLayerStorageMap")
public interface SkyDataLayerStorageMapAccessor {
    @Accessor("currentLowestY")
    int boundlessheights$lowest();

    @Accessor("topSections")
    Long2IntOpenHashMap boundlessheights$tops();
}
