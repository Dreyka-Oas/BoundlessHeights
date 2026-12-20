package oas.boundlessy.client;

import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import oas.boundlessy.BoundlessY;
import oas.boundlessy.cube.CubicLevel;
import oas.boundlessy.cube.WidePos;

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

    public static <T> void handle(T payload, BiConsumer<ClientCubes, T> action) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && CubicLevel.of(level) instanceof ClientCubes cubes && cubes.isEnabled()) {
            action.accept(cubes, payload);
        }
    }
}
