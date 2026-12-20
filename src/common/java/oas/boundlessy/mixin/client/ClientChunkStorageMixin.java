package oas.boundlessy.mixin.client;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.boundlessy.cube.Cube;
import oas.boundlessy.cube.CubeColumn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A chunk moved to a new storage, when the view distance changes, brings its cubes along. */
@Mixin(targets = "net.minecraft.client.multiplayer.ClientChunkCache$Storage")
public abstract class ClientChunkStorageMixin {
    @Shadow
    private void markSectionEmpty(long section) {
    }

    @Inject(method = "onChunkAdded", at = @At("TAIL"))
    private void boundlessy$listFilledCubes(LevelChunk chunk, CallbackInfo info) {
        for (Cube cube : CubeColumn.of(chunk).cubes()) {
            if (!cube.section().hasOnlyAir()) {
                markSectionEmpty(SectionPos.asLong(chunk.getPos().x(), cube.y(), chunk.getPos().z()));
            }
        }
    }
}
