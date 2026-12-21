package oas.dreyka.boundlessheights.net;

import java.util.function.BiConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import oas.dreyka.boundlessheights.net.message.Message;

/** Sends the mod's messages; each loader says how at start. */
public final class Network {
    private static BiConsumer<ServerPlayer, Message> sender = (player, message) -> { };

    private Network() {
    }

    public static void setSender(BiConsumer<ServerPlayer, Message> send) {
        sender = send;
    }

    /** Shown to a player who joins without the mod: plain text, since their game cannot translate it. */
    public static Component missingMod() {
        return Component.literal("This server needs the Boundless Heights mod.\nCe serveur demande le mod Boundless Heights.");
    }

    public static void send(ServerPlayer player, Message message) {
        sender.accept(player, message);
    }
}
