package oas.dreyka.boundlessheights.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import oas.dreyka.boundlessheights.BoundlessHeights;
import oas.dreyka.boundlessheights.client.ClientMessages;

/** NeoForge entry point of the client. */
@Mod(value = BoundlessHeights.MOD_ID, dist = Dist.CLIENT)
public final class BoundlessHeightsNeoForgeClient {
    public BoundlessHeightsNeoForgeClient() {
        ClientMessages.start();
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> ClientMessages.onDisconnected());
    }
}
