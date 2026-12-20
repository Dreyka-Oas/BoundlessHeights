package oas.boundlessy.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import oas.boundlessy.net.ColumnPayload;
import oas.boundlessy.net.CubePayload;
import oas.boundlessy.net.FloorPayload;
import oas.boundlessy.net.ForgetPayload;
import oas.boundlessy.net.HelloPayload;
import oas.boundlessy.net.LightPayload;
import oas.boundlessy.net.Network;

/** Fabric entry point shared by the client and the dedicated server: declares the messages and greets the clients. */
public final class BoundlessYFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundConfiguration().register(HelloPayload.TYPE, HelloPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(FloorPayload.TYPE, FloorPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ColumnPayload.TYPE, ColumnPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CubePayload.TYPE, CubePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(LightPayload.TYPE, LightPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ForgetPayload.TYPE, ForgetPayload.CODEC);
        Network.setSender(ServerPlayNetworking::send);
        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
            if (ServerConfigurationNetworking.canSend(handler, HelloPayload.TYPE)) {
                ServerConfigurationNetworking.send(handler, HelloPayload.INSTANCE);
            } else {
                handler.disconnect(Network.missingMod());
            }
        });
    }
}
