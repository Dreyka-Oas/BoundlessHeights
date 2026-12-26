package oas.dreyka.boundlesscosmos.client;

import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import oas.dreyka.boundlesscosmos.BoundlessCosmos;
import oas.dreyka.boundlesscosmos.client.air.ClientAir;
import oas.dreyka.boundlesscosmos.client.air.ClientNight;
import oas.dreyka.boundlesscosmos.cube.CubicLevel;
import oas.dreyka.boundlesscosmos.cube.pos.WidePos;
import oas.dreyka.boundlesscosmos.net.message.AirMessage;
import oas.dreyka.boundlesscosmos.net.message.ColumnMessage;
import oas.dreyka.boundlesscosmos.net.message.CubeMessage;
import oas.dreyka.boundlesscosmos.net.message.HomeMessage;
import oas.dreyka.boundlesscosmos.net.message.ForgetMessage;
import oas.dreyka.boundlesscosmos.net.message.LightMessage;
import oas.dreyka.boundlesscosmos.net.message.Message;
import oas.dreyka.boundlesscosmos.net.message.MessageKind;
import oas.dreyka.boundlesscosmos.net.message.NightMessage;

/** What the client does with the server's messages, the same for every loader. */
public final class ClientMessages {
    private ClientMessages() {
    }

    public static void start() {
        BoundlessCosmos.setClientCubes(ClientCubes::new);
    }

    /**
     * A server is taken for one without the mod until it says hello. In a local world both sides share the same
     * switch, so it must never move.
     */
    public static void onConnecting() {
        WidePos.setVanillaWire(!Minecraft.getInstance().hasSingleplayerServer());
    }

    public static void onHello() {
        WidePos.setVanillaWire(false);
    }

    public static void onDisconnected() {
        ClientNight.set(false);
        WidePos.setVanillaWire(false);
    }

    public static <T> void handle(T message, BiConsumer<ClientCubes, T> action) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && CubicLevel.of(level) instanceof ClientCubes cubes && cubes.isEnabled()) {
            action.accept(cubes, message);
        }
    }

    /** How a loader is told which method answers each message. */
    public interface Receivers {
        <T extends Message> void on(MessageKind<T> kind, BiConsumer<ClientCubes, T> action);
    }

    public static void listen(Receivers receivers) {
        receivers.on(HomeMessage.KIND, ClientCubes::onHome);
        receivers.on(ColumnMessage.KIND, ClientCubes::onColumn);
        receivers.on(CubeMessage.KIND, ClientCubes::onCube);
        receivers.on(LightMessage.KIND, ClientCubes::onLight);
        receivers.on(ForgetMessage.KIND, ClientCubes::onForget);
        receivers.on(AirMessage.KIND, (cubes, message) -> ClientAir.show(message));
        receivers.on(NightMessage.KIND, (cubes, message) -> ClientNight.set(message.night()));
    }
}
