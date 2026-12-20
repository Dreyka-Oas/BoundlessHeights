package oas.dreyka.boundlessheights.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import oas.dreyka.boundlessheights.client.ClientCubes;
import oas.dreyka.boundlessheights.client.SectionGrid;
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
    private final boolean boundlessheights$follows = ClientCubes.isActive();
    /** Lowest and highest blocks of the grid, for the search of visible sections. */
    @Unique
    private volatile LevelHeightAccessor boundlessheights$limits;

    /** Runs inside the constructor, before the field above has its value. */
    @ModifyExpressionValue(method = "setViewDistance", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getSectionsCount()I"))
    private int boundlessheights$layers(int normal, int renderDistance) {
        return ClientCubes.isActive() ? SectionGrid.reach(renderDistance) * 2 + 1 : normal;
    }

    @Redirect(method = "repositionCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/SectionPos;asLong(III)J"))
    private long boundlessheights$followHeight(int x, int y, int z, SectionPos camera) {
        return SectionPos.asLong(x, boundlessheights$follows ? SectionGrid.heightOf(y - boundlessheights$lowestNormal(), camera.y(), sectionGridSizeY) : y, z);
    }

    @Inject(method = "repositionCamera", at = @At("TAIL"))
    private void boundlessheights$moveLimits(SectionPos camera, CallbackInfo info) {
        boundlessheights$limits = boundlessheights$follows
            ? LevelHeightAccessor.create(SectionPos.sectionToBlockCoord(camera.y() - sectionGridSizeY / 2), SectionPos.sectionToBlockCoord(sectionGridSizeY))
            : null;
    }

    @ModifyReturnValue(method = "getLevelHeightAccessor", at = @At("RETURN"))
    private LevelHeightAccessor boundlessheights$limitsAround(LevelHeightAccessor level) {
        LevelHeightAccessor limits = boundlessheights$limits;
        return limits == null ? level : limits;
    }

    @Inject(method = "containsSection", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$containsAround(int x, int y, int z, CallbackInfoReturnable<Boolean> info) {
        if (boundlessheights$follows) {
            info.setReturnValue(Math.abs(x - cameraSectionPos.x()) <= viewDistance && Math.abs(z - cameraSectionPos.z()) <= viewDistance
                && Math.abs(y - cameraSectionPos.y()) <= sectionGridSizeY / 2);
        }
    }

    /** The game has already taken the lowest normal section away from the height. */
    @ModifyVariable(method = "getRenderSection(III)Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;", at = @At("STORE"), ordinal = 3)
    private int boundlessheights$layerOf(int layer) {
        return boundlessheights$follows ? SectionGrid.layerOf(layer + boundlessheights$lowestNormal(), sectionGridSizeY) : layer;
    }

    @Unique
    private int boundlessheights$lowestNormal() {
        return level.getMinSectionY();
    }
}
