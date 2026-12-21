package oas.dreyka.boundlessheights.fabric;

import java.util.function.BiConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import oas.dreyka.boundlessheights.client.ClientCubes;
import oas.dreyka.boundlessheights.client.ClientMessages;
import oas.dreyka.boundlessheights.net.message.HelloMessage;
import oas.dreyka.boundlessheights.net.message.Message;
import oas.dreyka.boundlessheights.net.message.MessageKind;
import oas.dreyka.boundlessheights.net.MessagePayload;

/** Fabric entry point of the client. */
public final class BoundlessHeightsFabricClient implements ClientModInitializer, ClientMessages.Receivers {
    @Override
    public void onInitializeClient() {
        ClientMessages.start();
        ClientConfigurationConnectionEvents.INIT.register((handler, client) -> ClientMessages.onConnecting());
        ClientConfigurationConnectionEvents.DISCONNECT.register((handler, client) -> ClientMessages.onDisconnected());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientMessages.onDisconnected());
        ClientConfigurationNetworking.registerGlobalReceiver(MessagePayload.typeOf(HelloMessage.KIND), (payload, context) -> ClientMessages.onHello());
        ClientMessages.listen(this);
    }

    @Override
    public <T extends Message> void on(MessageKind<T> kind, BiConsumer<ClientCubes, T> action) {
        ClientPlayNetworking.registerGlobalReceiver(MessagePayload.typeOf(kind), (payload, context) -> ClientMessages.handle(payload.message(), action));
    }
}
