package oas.dreyka.boundlessheights.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.core.SectionPos;
import oas.dreyka.boundlessheights.client.ClientCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The lowest and highest blocks that can be drawn move with the camera. */
@Mixin(ViewArea.class)
public abstract class ViewAreaMixin {
    @Shadow
    public abstract int minSectionY();

    @Shadow
    public abstract int maxSectionY();

    @ModifyReturnValue(method = "minY", at = @At("RETURN"))
    private int boundlessheights$lowestAround(int minY) {
        return ClientCubes.isActive() ? SectionPos.sectionToBlockCoord(minSectionY()) : minY;
    }

    @ModifyReturnValue(method = "maxY", at = @At("RETURN"))
    private int boundlessheights$highestAround(int maxY) {
        return ClientCubes.isActive() ? SectionPos.sectionToBlockCoord(maxSectionY(), 15) : maxY;
    }
}
