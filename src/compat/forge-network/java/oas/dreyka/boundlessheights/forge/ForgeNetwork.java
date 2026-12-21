package oas.dreyka.boundlessheights.forge;

import net.minecraft.server.network.ConfigurationTask;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.network.config.SimpleConfigurationTask;
import oas.dreyka.boundlessheights.client.ClientReceiver;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.net.message.HelloMessage;
import oas.dreyka.boundlessheights.net.message.Message;
import oas.dreyka.boundlessheights.net.message.MessageKind;
import oas.dreyka.boundlessheights.net.Network;

/** The messages of the mod over the channels of Forge. */
final class ForgeNetwork {
    /** A client with the mod can join a server without it; Forge itself refuses the opposite. */
    private static final SimpleChannel CHANNEL = ChannelBuilder.named(Game.id("main")).networkProtocolVersion(1).optionalServer().simpleChannel();
    private static final ConfigurationTask.Type GREETING = new ConfigurationTask.Type("boundlessheights:hello");

    private ForgeNetwork() {
    }

    static void register() {
        CHANNEL.messageBuilder(HelloMessage.class, NetworkDirection.CONFIGURATION_TO_CLIENT)
            .encoder(HelloMessage::write).decoder(HelloMessage.KIND.reader()::apply)
            .consumerNetworkThread((message, context) -> {
                ClientReceiver.onHello();
                context.setPacketHandled(true);
            }).add();
        MessageKind.inGame().forEach(ForgeNetwork::declare);
        CHANNEL.build();
        Network.setSender((player, message) -> CHANNEL.send(message, PacketDistributor.PLAYER.with(player)));
    }

    private static <T extends Message> void declare(MessageKind<T> kind) {
        CHANNEL.messageBuilder(kind.type(), NetworkDirection.PLAY_TO_CLIENT)
            .encoder(Message::write).decoder(kind.reader()::apply)
            .consumerNetworkThread((message, context) -> {
                ClientQueue.add(context.getConnection(), () -> ClientReceiver.onMessage(message));
                context.setPacketHandled(true);
            }).add();
    }

    static ConfigurationTask greeting() {
        return new SimpleConfigurationTask(GREETING, context -> CHANNEL.send(HelloMessage.INSTANCE, context.getConnection()));
    }
}
