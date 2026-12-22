package oas.dreyka.boundlesscosmos.mixin.client;

import net.minecraft.client.multiplayer.ClientChunkCache;
import oas.dreyka.boundlesscosmos.client.ClientCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Above and below the normal range the list of empty sections holds the filled ones instead. */
@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCacheMixin {
    @ModifyVariable(method = "onSectionEmptinessChanged", at = @At("HEAD"), argsOnly = true)
    private boolean boundlesscosmos$listFilledCubes(boolean empty, int x, int y, int z) {
        return empty != ClientCubes.isOuter(y);
    }
}
