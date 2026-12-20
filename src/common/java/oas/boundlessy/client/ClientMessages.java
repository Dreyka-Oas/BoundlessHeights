package oas.boundlessy.client;

import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import oas.boundlessy.BoundlessY;
import oas.boundlessy.cube.CubicLevel;
import oas.boundlessy.cube.WidePos;
import oas.boundlessy.net.ColumnMessage;
import oas.boundlessy.net.CubeMessage;
import oas.boundlessy.net.FloorMessage;
import oas.boundlessy.net.ForgetMessage;
import oas.boundlessy.net.LightMessage;
import oas.boundlessy.net.Message;
import oas.boundlessy.net.MessageKind;

/** What the client does with the server's messages, the same for every loader. */
public final class ClientMessages {
    private ClientMessages() {
    }

    public static void start() {
        BoundlessY.setClientCubes(ClientCubes::new);
    }

    /**
     * A server is taken for one without the mod until it says hello. In a local world both sides share the same
     * switch, so it must never move.
     */
    public static void onConnecting() {
        if (!Minecraft.getInstance().hasSingleplayerServer()) {
            WidePos.setVanillaWire(true);
        }
    }

    public static void onHello() {
        WidePos.setVanillaWire(false);
    }

    public static void onDisconnected() {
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
        receivers.on(FloorMessage.KIND, ClientCubes::onFloor);
        receivers.on(ColumnMessage.KIND, ClientCubes::onColumn);
        receivers.on(CubeMessage.KIND, ClientCubes::onCube);
        receivers.on(LightMessage.KIND, ClientCubes::onLight);
        receivers.on(ForgetMessage.KIND, ClientCubes::onForget);
    }
}
