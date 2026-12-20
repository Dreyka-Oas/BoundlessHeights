package oas.boundlessy.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.boundlessy.cube.CubeColumn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "unload", at = @At("HEAD"))
    private void boundlessy$dropCubes(LevelChunk chunk, CallbackInfo info) {
        CubeColumn column = CubeColumn.of(chunk);
        column.world().onCleared(column);
    }
}
