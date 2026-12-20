package oas.boundlessy.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.Optional;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.storage.SectionStorage;
import oas.boundlessy.server.PoiSections;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beds, portals and workstations in cubes. They are not saved here: they are found again in the blocks each time a
 * cube is loaded.
 */
@Mixin(SectionStorage.class)
public abstract class SectionStorageMixin<R> implements PoiSections {
    @Shadow
    @Final
    private Long2ObjectMap<Optional<R>> storage;
    @Shadow
    @Final
    protected LevelHeightAccessor levelHeightAccessor;

    @Override
    public void boundlessy$forget(long section) {
        storage.remove(section);
    }

    @Inject(method = "getOrLoad", at = @At("HEAD"), cancellable = true)
    private void boundlessy$cubeSection(long section, CallbackInfoReturnable<Optional<R>> info) {
        int y = SectionPos.y(section);
        if (y < levelHeightAccessor.getMinSectionY() || y > levelHeightAccessor.getMaxSectionY()) {
            Optional<R> known = storage.get(section);
            info.setReturnValue(known == null ? Optional.empty() : known);
        }
    }
}
