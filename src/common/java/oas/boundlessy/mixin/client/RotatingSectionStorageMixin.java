package oas.boundlessy.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.RotatingSectionStorage;
import net.minecraft.core.SectionPos;
import oas.boundlessy.client.ClientCubes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The grid of sections around the camera follows it on X and Z; here it follows it on Y in the same way, so the number
 * of sections depends on the view distance and never on the height of the world.
 */
@Mixin(RotatingSectionStorage.class)
public abstract class RotatingSectionStorageMixin {
    /** Twenty-four sections, the height of a normal world, are enough above and below the eyes. */
    @Unique
    private static final int BOUNDLESSY$MAX_REACH = 24;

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
    private final boolean boundlessy$follows = ClientCubes.isActive();

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static int boundlessy$lowest(int minY, int radius) {
        return ClientCubes.isActive() ? -Math.min(radius, BOUNDLESSY$MAX_REACH) : minY;
    }

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private static int boundlessy$highest(int maxY, int radius) {
        return ClientCubes.isActive() ? Math.min(radius, BOUNDLESSY$MAX_REACH) : maxY;
    }

    /** Height of the section held by one layer of the grid when the camera is at the given height. */
    @Unique
    private int boundlessy$heightOf(int gridY, int centerY) {
        int lowest = centerY - (sectionGridSizeY >> 1);
        return lowest + Math.floorMod(gridY - lowest, sectionGridSizeY);
    }

    @Redirect(method = "repositionCenter", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/SectionPos;asLong(III)J"))
    private long boundlessy$followHeight(int x, int y, int z, SectionPos center) {
        return SectionPos.asLong(x, boundlessy$follows ? boundlessy$heightOf(y + (sectionGridSizeY >> 1), center.y()) : y, z);
    }

    @Inject(method = "containsSection", at = @At("HEAD"), cancellable = true)
    private void boundlessy$containsAround(int x, int y, int z, CallbackInfoReturnable<Boolean> info) {
        if (boundlessy$follows) {
            info.setReturnValue(Math.abs(x - centerSectionPos.x()) <= radius && Math.abs(z - centerSectionPos.z()) <= radius
                && Math.abs(y - centerSectionPos.y()) <= sectionGridSizeY >> 1);
        }
    }

    /** Layers are then named by height alone, as {@link #boundlessy$heightOf} expects. */
    @Redirect(method = "getValue(III)Lnet/minecraft/client/RotatingSectionStorage$Value;", at = @At(value = "FIELD", target = "Lnet/minecraft/client/RotatingSectionStorage;minY:I"))
    private int boundlessy$firstLayer(RotatingSectionStorage<?> storage) {
        return boundlessy$follows ? 0 : minY;
    }

    @ModifyVariable(method = "getSectionIndex", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int boundlessy$layerOf(int y) {
        return boundlessy$follows ? Math.floorMod(y, sectionGridSizeY) : y;
    }

    @ModifyReturnValue(method = "minY", at = @At("RETURN"))
    private int boundlessy$lowestAround(int minY) {
        return boundlessy$follows ? centerSectionPos.y() - (sectionGridSizeY >> 1) : minY;
    }

    @ModifyReturnValue(method = "maxY", at = @At("RETURN"))
    private int boundlessy$highestAround(int maxY) {
        return boundlessy$follows ? centerSectionPos.y() + (sectionGridSizeY >> 1) : maxY;
    }
}
