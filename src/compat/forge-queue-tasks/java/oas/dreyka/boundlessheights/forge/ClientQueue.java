package oas.dreyka.boundlessheights.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;

/** Brings a message to the game thread, in order with the packets of the game itself. */
final class ClientQueue {
    private ClientQueue() {
    }

    static void add(Connection connection, Runnable action) {
        Minecraft.getInstance().execute(action);
    }
}
