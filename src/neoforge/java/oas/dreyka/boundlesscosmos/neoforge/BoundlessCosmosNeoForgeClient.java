package oas.dreyka.boundlesscosmos.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import oas.dreyka.boundlesscosmos.BoundlessCosmos;
import oas.dreyka.boundlesscosmos.client.ClientMessages;

/** NeoForge entry point of the client. */
@Mod(value = BoundlessCosmos.MOD_ID, dist = Dist.CLIENT)
public final class BoundlessCosmosNeoForgeClient {
    public BoundlessCosmosNeoForgeClient() {
        ClientMessages.start();
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> ClientMessages.onDisconnected());
    }
}
