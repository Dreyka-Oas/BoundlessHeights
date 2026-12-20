package oas.boundlessy.fabric;

import java.util.function.BiConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import oas.boundlessy.client.ClientCubes;
import oas.boundlessy.client.ClientMessages;
import oas.boundlessy.net.ColumnPayload;
import oas.boundlessy.net.CubePayload;
import oas.boundlessy.net.FloorPayload;
import oas.boundlessy.net.ForgetPayload;
import oas.boundlessy.net.HelloPayload;
import oas.boundlessy.net.LightPayload;

/** Fabric entry point of the client. */
public final class BoundlessYFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientMessages.start();
        ClientConfigurationConnectionEvents.INIT.register((handler, client) -> ClientMessages.onConnecting());
        ClientConfigurationConnectionEvents.DISCONNECT.register((handler, client) -> ClientMessages.onDisconnected());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientMessages.onDisconnected());
        ClientConfigurationNetworking.registerGlobalReceiver(HelloPayload.TYPE, (payload, context) -> ClientMessages.onHello());
        receive(FloorPayload.TYPE, ClientCubes::onFloor);
        receive(ColumnPayload.TYPE, ClientCubes::onColumn);
        receive(CubePayload.TYPE, ClientCubes::onCube);
        receive(LightPayload.TYPE, ClientCubes::onLight);
        receive(ForgetPayload.TYPE, ClientCubes::onForget);
    }

    private static <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, BiConsumer<ClientCubes, T> action) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> ClientMessages.handle(payload, action));
    }
}
