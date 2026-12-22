package oas.dreyka.boundlesscosmos.fabric;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import oas.dreyka.boundlesscosmos.client.ClientCubes;
import oas.dreyka.boundlesscosmos.client.ClientMessages;
import oas.dreyka.boundlesscosmos.compat.Game;
import oas.dreyka.boundlesscosmos.net.message.Message;
import oas.dreyka.boundlesscosmos.net.message.MessageKind;

/** Fabric entry point of the client. */
public final class BoundlessCosmosFabricClient implements ClientModInitializer, ClientMessages.Receivers {
    @Override
    public void onInitializeClient() {
        ClientMessages.start();
        ClientLoginConnectionEvents.INIT.register((handler, client) -> ClientMessages.onConnecting());
        ClientLoginConnectionEvents.DISCONNECT.register((handler, client) -> ClientMessages.onDisconnected());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientMessages.onDisconnected());
        ClientLoginNetworking.registerGlobalReceiver(BoundlessCosmosFabric.HELLO, (client, handler, question, listeners) -> {
            ClientMessages.onHello();
            return CompletableFuture.completedFuture(PacketByteBufs.empty());
        });
        ClientMessages.listen(this);
    }

    /** Read on the network thread, where the buffer lives, then handled in order with the game's own packets. */
    @Override
    public <T extends Message> void on(MessageKind<T> kind, BiConsumer<ClientCubes, T> action) {
        ClientPlayNetworking.registerGlobalReceiver(Game.id(kind.name()), (client, handler, input, sender) -> {
            T message = kind.reader().apply(input);
            client.execute(() -> ClientMessages.handle(message, action));
        });
    }
}
