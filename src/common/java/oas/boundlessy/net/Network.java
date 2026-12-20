package oas.boundlessy.net;

import java.util.function.BiConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Sends the mod's messages; each loader says how at start. */
public final class Network {
    private static BiConsumer<ServerPlayer, CustomPacketPayload> sender = (player, payload) -> { };

    private Network() {
    }

    public static void setSender(BiConsumer<ServerPlayer, CustomPacketPayload> send) {
        sender = send;
    }

    /** Shown to a player who joins without the mod: plain text, since their game cannot translate it. */
    public static Component missingMod() {
        return Component.literal("This server needs the BoundlessY mod.\nCe serveur demande le mod BoundlessY.");
    }

    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        sender.accept(player, payload);
    }
}
