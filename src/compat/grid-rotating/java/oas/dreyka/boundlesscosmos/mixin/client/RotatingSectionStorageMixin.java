package oas.dreyka.boundlesscosmos.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.RotatingSectionStorage;
import net.minecraft.core.SectionPos;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes the grid of drawn sections follow the camera on Y: see {@link SectionGrid}. */
@Mixin(RotatingSectionStorage.class)
public abstract class RotatingSectionStorageMixin {
    @Shadow
    @Final
    private int radius;
    @Shadow
    @Final
    private int sectionGridSizeY;
    @Shadow
    @Final
    private int minY;
    @Shadow
    private SectionPos centerSectionPos;

    @Unique
    private final boolean boundlesscosmos$follows = ClientCubes.isActive();

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static int boundlesscosmos$lowest(int minY, int radius) {
        return ClientCubes.isActive() ? -SectionGrid.reach(radius) : minY;
    }

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private static int boundlesscosmos$highest(int maxY, int radius) {
        return ClientCubes.isActive() ? SectionGrid.reach(radius) : maxY;
    }

    @Redirect(method = "repositionCenter", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/SectionPos;asLong(III)J"))
    private long boundlesscosmos$followHeight(int x, int y, int z, SectionPos center) {
        return SectionPos.asLong(x, boundlesscosmos$follows ? SectionGrid.heightOf(y + (sectionGridSizeY >> 1), center.y(), sectionGridSizeY) : y, z);
    }

    @Inject(method = "containsSection", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$containsAround(int x, int y, int z, CallbackInfoReturnable<Boolean> info) {
        if (boundlesscosmos$follows) {
            info.setReturnValue(Math.abs(x - centerSectionPos.x()) <= radius && Math.abs(z - centerSectionPos.z()) <= radius
                && Math.abs(y - centerSectionPos.y()) <= sectionGridSizeY >> 1);
        }
    }

    /** Layers are then named by height alone, as {@link SectionGrid} expects. */
    @Redirect(method = "getValue(III)Lnet/minecraft/client/RotatingSectionStorage$Value;", at = @At(value = "FIELD", target = "Lnet/minecraft/client/RotatingSectionStorage;minY:I"))
    private int boundlesscosmos$firstLayer(RotatingSectionStorage<?> storage) {
        return boundlesscosmos$follows ? 0 : minY;
    }

    @ModifyVariable(method = "getSectionIndex", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int boundlesscosmos$layerOf(int y) {
        return boundlesscosmos$follows ? SectionGrid.layerOf(y, sectionGridSizeY) : y;
    }

    @ModifyReturnValue(method = "minY", at = @At("RETURN"))
    private int boundlesscosmos$lowestAround(int minY) {
        return boundlesscosmos$follows ? centerSectionPos.y() - (sectionGridSizeY >> 1) : minY;
    }

    @ModifyReturnValue(method = "maxY", at = @At("RETURN"))
    private int boundlesscosmos$highestAround(int maxY) {
        return boundlesscosmos$follows ? centerSectionPos.y() + (sectionGridSizeY >> 1) : maxY;
    }
}
