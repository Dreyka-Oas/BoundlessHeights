package oas.dreyka.boundlesscosmos.fabric;

import java.util.function.BiConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import oas.dreyka.boundlesscosmos.client.ClientCubes;
import oas.dreyka.boundlesscosmos.client.ClientMessages;
import oas.dreyka.boundlesscosmos.net.message.HelloMessage;
import oas.dreyka.boundlesscosmos.net.message.Message;
import oas.dreyka.boundlesscosmos.net.message.MessageKind;
import oas.dreyka.boundlesscosmos.net.MessagePayload;

/** Fabric entry point of the client. */
public final class BoundlessCosmosFabricClient implements ClientModInitializer, ClientMessages.Receivers {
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
