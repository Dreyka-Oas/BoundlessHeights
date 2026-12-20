package oas.dreyka.boundlessheights.mixin.client;

import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
import oas.dreyka.boundlessheights.client.ClientMessages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** These loaders have no event for the start of a connection, before the server has said anything. */
@Mixin(ClientConfigurationPacketListenerImpl.class)
public abstract class ConnectingMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void boundlessheights$connecting(CallbackInfo info) {
        ClientMessages.onConnecting();
    }
}
