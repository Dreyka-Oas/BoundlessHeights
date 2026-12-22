package oas.dreyka.boundlesscosmos.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlesscosmos.client.WidthOptions;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A chunk that leaves the game of a player takes its cubes with it, and the widths follow the settings. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "unload", at = @At("HEAD"))
    private void boundlesscosmos$dropCubes(LevelChunk chunk, CallbackInfo info) {
        CubeColumn column = CubeColumn.of(chunk);
        column.world().onCleared(column);
    }

    @Inject(method = "tickEntities", at = @At("HEAD"))
    private void boundlesscosmos$followSettings(CallbackInfo info) {
        WidthOptions.apply();
    }
}
