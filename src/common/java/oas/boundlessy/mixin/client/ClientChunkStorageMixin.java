package oas.boundlessy.mixin.client;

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
    public abstract void onSectionEmptinessChanged(int x, int y, int z, boolean empty);

    @Inject(method = "onChunkAdded", at = @At("TAIL"))
    private void boundlessy$listFilledCubes(LevelChunk chunk, CallbackInfo info) {
        for (Cube cube : CubeColumn.of(chunk).cubes()) {
            if (!cube.section().hasOnlyAir()) {
                onSectionEmptinessChanged(chunk.getPos().x(), cube.y(), chunk.getPos().z(), true);
            }
        }
    }
}
