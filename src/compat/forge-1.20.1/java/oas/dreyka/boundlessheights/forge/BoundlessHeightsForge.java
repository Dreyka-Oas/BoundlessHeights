package oas.dreyka.boundlessheights.forge;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import oas.dreyka.boundlessheights.BoundlessHeights;
import oas.dreyka.boundlessheights.client.ClientMessages;
import oas.dreyka.boundlessheights.client.ClientReceiver;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.net.message.Message;
import oas.dreyka.boundlessheights.net.message.MessageKind;
import oas.dreyka.boundlessheights.net.Network;

/** Forge entry point: this version greets the clients while they log in. */
@Mod(BoundlessHeights.MOD_ID)
public final class BoundlessHeightsForge {
    private static final String PROTOCOL = "1";
    /** A client with the mod can join a server without it; Forge itself refuses the opposite. */
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        Game.id("main"), () -> PROTOCOL, NetworkRegistry.acceptMissingOr(PROTOCOL), PROTOCOL::equals);

    public BoundlessHeightsForge() {
        Settings.register();
        CHANNEL.messageBuilder(LoginHello.class, 0, NetworkDirection.LOGIN_TO_CLIENT)
            .encoder((message, output) -> { }).decoder(input -> new LoginHello())
            .markAsLoginPacket().noResponse()
            .consumerNetworkThread((message, context) -> {
                ClientReceiver.onHello();
                context.get().setPacketHandled(true);
            }).add();
        int index = 1;
        for (MessageKind<?> kind : MessageKind.inGame()) {
            declare(kind, index++);
        }
        Network.setSender((player, message) -> CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.start();
        }
    }

    private static <T extends Message> void declare(MessageKind<T> kind, int index) {
        CHANNEL.messageBuilder(kind.type(), index, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(Message::write).decoder(kind.reader()::apply)
            .consumerNetworkThread((message, context) -> {
                Client.deliver(message);
                context.get().setPacketHandled(true);
            }).add();
    }

    /** Kept apart so that a dedicated server never loads a client class. */
    private static final class Client {
        private static void start() {
            ClientMessages.start();
            MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientMessages.onDisconnected());
        }

        private static void deliver(Message message) {
            Minecraft.getInstance().execute(() -> ClientReceiver.onMessage(message));
        }
    }
}
