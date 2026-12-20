package oas.boundlessy.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.boundlessy.client.ClientCubes;
import oas.boundlessy.cube.ChunkPlace;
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

    @Inject(method = {"onChunkAdded", "addEmptySections"}, at = @At("TAIL"))
    private void boundlessy$listFilledCubes(LevelChunk chunk, CallbackInfo info) {
        for (Cube cube : CubeColumn.of(chunk).cubes()) {
            if (!cube.section().hasOnlyAir()) {
                onSectionEmptinessChanged(ChunkPlace.x(chunk.getPos()), cube.y(), ChunkPlace.z(chunk.getPos()), true);
            }
        }
    }

    /** An unloaded chunk may already be out of range: its cubes must still leave the list. */
    @ModifyExpressionValue(method = "onSectionEmptinessChanged", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientChunkCache$Storage;inRange(II)Z"))
    private boolean boundlessy$alwaysForget(boolean inRange, int x, int y, int z) {
        return inRange || ClientCubes.isOuter(y);
    }
}
