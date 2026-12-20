package oas.dreyka.boundlessheights.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.network.GatherLoginConfigurationTasksEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import oas.dreyka.boundlessheights.BoundlessHeights;
import oas.dreyka.boundlessheights.client.ClientMessages;
import oas.dreyka.boundlessheights.config.Settings;

/** Forge entry point. */
@Mod(BoundlessHeights.MOD_ID)
public final class BoundlessHeightsForge {
    public BoundlessHeightsForge() {
        Settings.register();
        ForgeNetwork.register();
        MinecraftForge.EVENT_BUS.addListener((GatherLoginConfigurationTasksEvent event) -> event.addTask(ForgeNetwork.greeting()));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.start();
        }
    }

    /** Kept apart so that a dedicated server never loads a client class. */
    private static final class Client {
        private static void start() {
            ClientMessages.start();
            MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientMessages.onDisconnected());
        }
    }
}
