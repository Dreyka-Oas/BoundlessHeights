package oas.dreyka.boundlesscosmos.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.Optional;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.storage.SectionStorage;
import oas.dreyka.boundlesscosmos.compat.Game;
import oas.dreyka.boundlesscosmos.server.PoiSections;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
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
    public void boundlesscosmos$forget(long section) {
        storage.remove(section);
    }

    @Inject(method = "getOrLoad", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$cubeSection(long section, CallbackInfoReturnable<Optional<R>> info) {
        if (boundlesscosmos$isCube(section)) {
            info.setReturnValue(boundlesscosmos$known(section));
        }
    }

    /** Before 1.21.4 the game only forgets a changed section inside the column, and saves any other one forever. */
    @Inject(method = "setDirty", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$neverSaveCube(long section, CallbackInfo info) {
        if (boundlesscosmos$isCube(section)) {
            info.cancel();
        }
    }

    @Unique
    private boolean boundlesscosmos$isCube(long section) {
        int first = SectionPos.blockToSectionCoord(Game.minY(levelHeightAccessor));
        int y = SectionPos.y(section);
        return y < first || y >= first + levelHeightAccessor.getSectionsCount();
    }

    @Override
    public Optional<R> boundlesscosmos$known(long section) {
        Optional<R> known = storage.get(section);
        return known == null ? Optional.empty() : known;
    }

    @Override
    public ServerLevel boundlesscosmos$level() {
        return levelHeightAccessor instanceof ServerLevel level ? level : null;
    }
}
