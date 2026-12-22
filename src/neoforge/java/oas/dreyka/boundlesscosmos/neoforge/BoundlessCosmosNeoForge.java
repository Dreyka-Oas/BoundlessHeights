package oas.dreyka.boundlesscosmos.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import oas.dreyka.boundlesscosmos.BoundlessCosmos;
import oas.dreyka.boundlesscosmos.client.ClientReceiver;
import oas.dreyka.boundlesscosmos.config.Settings;
import oas.dreyka.boundlesscosmos.net.message.HelloMessage;
import oas.dreyka.boundlesscosmos.net.message.Message;
import oas.dreyka.boundlesscosmos.net.message.MessageKind;
import oas.dreyka.boundlesscosmos.net.MessagePayload;
import oas.dreyka.boundlesscosmos.net.Network;

/** NeoForge entry point shared by the client and the dedicated server: declares the messages and greets the clients. */
@Mod(BoundlessCosmos.MOD_ID)
public final class BoundlessCosmosNeoForge {
    private static final String PROTOCOL = "1";

    public BoundlessCosmosNeoForge(IEventBus modBus) {
        Settings.register();
        modBus.addListener(BoundlessCosmosNeoForge::declareMessages);
        modBus.addListener(BoundlessCosmosNeoForge::greet);
        Network.setSender((player, message) -> PacketDistributor.sendToPlayer(player, new MessagePayload<>(message)));
    }

    /** Optional for the loader, so a client with the mod can still join a server without it. */
    private static void declareMessages(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL).optional();
        registrar.executesOn(HandlerThread.NETWORK).configurationToClient(
            MessagePayload.typeOf(HelloMessage.KIND), MessagePayload.codecOf(HelloMessage.KIND), (payload, context) -> ClientReceiver.onHello());
        MessageKind.inGame().forEach(kind -> declare(registrar, kind));
    }

    private static <T extends Message> void declare(PayloadRegistrar registrar, MessageKind<T> kind) {
        registrar.playToClient(MessagePayload.typeOf(kind), MessagePayload.codecOf(kind), (payload, context) -> ClientReceiver.onMessage(payload.message()));
    }

    private static void greet(RegisterConfigurationTasksEvent event) {
        if (event.getListener().hasChannel(MessagePayload.typeOf(HelloMessage.KIND))) {
            event.getListener().send(new MessagePayload<>(HelloMessage.INSTANCE));
        } else {
            event.getListener().disconnect(Network.missingMod());
        }
    }
}
