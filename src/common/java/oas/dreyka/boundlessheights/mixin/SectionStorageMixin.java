package oas.dreyka.boundlessheights.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.Optional;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.storage.SectionStorage;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.server.PoiSections;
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
public abstract class SectionStorageMixin<R> implements PoiSections<R> {
    @Shadow
    @Final
    private Long2ObjectMap<Optional<R>> storage;
    @Shadow
    @Final
    protected LevelHeightAccessor levelHeightAccessor;

    @Override
    public void boundlessheights$forget(long section) {
        storage.remove(section);
    }

    @Inject(method = "getOrLoad", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$cubeSection(long section, CallbackInfoReturnable<Optional<R>> info) {
        int first = SectionPos.blockToSectionCoord(Game.minY(levelHeightAccessor));
        int y = SectionPos.y(section);
        if (y < first || y >= first + levelHeightAccessor.getSectionsCount()) {
            info.setReturnValue(boundlessheights$known(section));
        }
    }

    @Override
    public Optional<R> boundlessheights$known(long section) {
        Optional<R> known = storage.get(section);
        return known == null ? Optional.empty() : known;
    }

    @Override
    public ServerLevel boundlessheights$level() {
        return levelHeightAccessor instanceof ServerLevel level ? level : null;
    }
}
