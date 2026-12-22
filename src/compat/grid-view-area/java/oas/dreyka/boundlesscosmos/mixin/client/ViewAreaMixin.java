package oas.dreyka.boundlesscosmos.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import oas.dreyka.boundlesscosmos.client.ClientCubes;
import oas.dreyka.boundlesscosmos.client.SectionGrid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes the grid of drawn sections follow the camera on Y: see {@link SectionGrid}. */
@Mixin(ViewArea.class)
public abstract class ViewAreaMixin {
    @Shadow
    @Final
    protected Level level;
    @Shadow
    protected int sectionGridSizeY;
    @Shadow
    private int viewDistance;
    @Shadow
    private SectionPos cameraSectionPos;

    @Unique
    private final boolean boundlesscosmos$follows = ClientCubes.isActive();
    /** Lowest and highest blocks of the grid, for the search of visible sections. */
    @Unique
    private volatile LevelHeightAccessor boundlesscosmos$limits;

    /** Runs inside the constructor, before the field above has its value. */
    @ModifyExpressionValue(method = "setViewDistance", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getSectionsCount()I"))
    private int boundlesscosmos$layers(int normal, int renderDistance) {
        return ClientCubes.isActive() ? SectionGrid.reach(renderDistance) * 2 + 1 : normal;
    }

    @Redirect(method = "repositionCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/SectionPos;asLong(III)J"))
    private long boundlesscosmos$followHeight(int x, int y, int z, SectionPos camera) {
        return SectionPos.asLong(x, boundlesscosmos$follows ? SectionGrid.heightOf(y - boundlesscosmos$lowestNormal(), camera.y(), sectionGridSizeY) : y, z);
    }

    @Inject(method = "repositionCamera", at = @At("TAIL"))
    private void boundlesscosmos$moveLimits(SectionPos camera, CallbackInfo info) {
        boundlesscosmos$limits = boundlesscosmos$follows
            ? LevelHeightAccessor.create(SectionPos.sectionToBlockCoord(camera.y() - sectionGridSizeY / 2), SectionPos.sectionToBlockCoord(sectionGridSizeY))
            : null;
    }

    @ModifyReturnValue(method = "getLevelHeightAccessor", at = @At("RETURN"))
    private LevelHeightAccessor boundlesscosmos$limitsAround(LevelHeightAccessor level) {
        LevelHeightAccessor limits = boundlesscosmos$limits;
        return limits == null ? level : limits;
    }

    @Inject(method = "containsSection", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$containsAround(int x, int y, int z, CallbackInfoReturnable<Boolean> info) {
        if (boundlesscosmos$follows) {
            info.setReturnValue(Math.abs(x - cameraSectionPos.x()) <= viewDistance && Math.abs(z - cameraSectionPos.z()) <= viewDistance
                && Math.abs(y - cameraSectionPos.y()) <= sectionGridSizeY / 2);
        }
    }

    /** The game has already taken the lowest normal section away from the height. */
    @ModifyVariable(method = "getRenderSection(III)Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;", at = @At("STORE"), ordinal = 3)
    private int boundlesscosmos$layerOf(int layer) {
        return boundlesscosmos$follows ? SectionGrid.layerOf(layer + boundlesscosmos$lowestNormal(), sectionGridSizeY) : layer;
    }

    @Unique
    private int boundlesscosmos$lowestNormal() {
        return level.getMinSectionY();
    }
}
