package oas.dreyka.boundlessheights.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.net.message.HelloMessage;
import oas.dreyka.boundlessheights.net.message.Message;
import oas.dreyka.boundlessheights.net.message.MessageKind;
import oas.dreyka.boundlessheights.net.MessagePayload;
import oas.dreyka.boundlessheights.net.Network;

/** Fabric entry point shared by the client and the dedicated server: declares the messages and greets the clients. */
public final class BoundlessHeightsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Settings.register();
        declare(Registries.beforeGame(), HelloMessage.KIND);
        MessageKind.inGame().forEach(kind -> declare(Registries.inGame(), kind));
        Network.setSender((player, message) -> ServerPlayNetworking.send(player, new MessagePayload<>(message)));
        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
            if (ServerConfigurationNetworking.canSend(handler, MessagePayload.typeOf(HelloMessage.KIND))) {
                ServerConfigurationNetworking.send(handler, new MessagePayload<>(HelloMessage.INSTANCE));
            } else {
                handler.disconnect(Network.missingMod());
            }
        });
    }

    private static <B extends FriendlyByteBuf, T extends Message> void declare(PayloadTypeRegistry<B> registry, MessageKind<T> kind) {
        registry.register(MessagePayload.typeOf(kind), MessagePayload.codecOf(kind));
    }
}
