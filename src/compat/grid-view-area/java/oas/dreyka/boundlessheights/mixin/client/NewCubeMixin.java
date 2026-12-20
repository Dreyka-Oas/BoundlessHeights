package oas.dreyka.boundlessheights.mixin.client;

import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import oas.dreyka.boundlessheights.client.ClientCubes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A cube that just got blocks is drawn at once, without waiting for the camera to move. */
@Mixin(ClientChunkCache.class)
public abstract class NewCubeMixin {
    @Shadow
    @Final
    private ClientLevel level;

    @Inject(method = "onSectionEmptinessChanged", at = @At("TAIL"))
    private void boundlessheights$showNewCube(int x, int y, int z, boolean empty, CallbackInfo info) {
        if (ClientCubes.isOuter(y)) {
            level.onSectionBecomingNonEmpty(SectionPos.asLong(x, y, z));
        }
    }
}
