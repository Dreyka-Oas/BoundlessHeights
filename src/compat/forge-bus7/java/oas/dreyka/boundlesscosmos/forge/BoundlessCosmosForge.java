package oas.dreyka.boundlesscosmos.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.network.GatherLoginConfigurationTasksEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import oas.dreyka.boundlesscosmos.BoundlessCosmos;
import oas.dreyka.boundlesscosmos.client.ClientMessages;
import oas.dreyka.boundlesscosmos.config.Settings;

/** Forge entry point. */
@Mod(BoundlessCosmos.MOD_ID)
public final class BoundlessCosmosForge {
    public BoundlessCosmosForge() {
        Settings.register();
        ForgeNetwork.register();
        GatherLoginConfigurationTasksEvent.BUS.addListener(event -> event.addTask(ForgeNetwork.greeting()));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.start();
        }
    }

    /** Kept apart so that a dedicated server never loads a client class. */
    private static final class Client {
        private static void start() {
            ClientMessages.start();
            ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> ClientMessages.onDisconnected());
        }
    }
}
