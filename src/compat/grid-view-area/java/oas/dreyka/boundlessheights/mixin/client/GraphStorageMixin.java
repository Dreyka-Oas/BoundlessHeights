package oas.dreyka.boundlessheights.mixin.client;

import net.minecraft.core.SectionPos;
import oas.dreyka.boundlessheights.client.ClientCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The tree of visible sections starts at the bottom of the grid, which follows the camera, not at that of the world. */
@Mixin(targets = "net.minecraft.client.renderer.SectionOcclusionGraph$GraphStorage")
public abstract class GraphStorageMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Octree;<init>(Lnet/minecraft/core/SectionPos;III)V"), index = 3)
    private int boundlessheights$lowestAround(SectionPos camera, int viewDistance, int layers, int minY) {
        return ClientCubes.isActive() ? SectionPos.sectionToBlockCoord(camera.y() - layers / 2) : minY;
    }
}
