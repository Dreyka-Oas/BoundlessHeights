package oas.dreyka.boundlessheights.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketProcessor;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.GamePacketTypes;

/**
 * Brings a message to the game thread, in order with the packets of the game itself.
 *
 * <p>Since 1.21.9 the game keeps its packets in a queue of their own. The one of Forge is another: a cube could come out
 * of it before the chunk it belongs to.
 */
final class ClientQueue {
    private ClientQueue() {
    }

    static void add(Connection connection, Runnable action) {
        PacketProcessor queue = Minecraft.getInstance().packetProcessor();
        if (queue.isSameThread()) {
            action.run();
        } else if (connection.getPacketListener() instanceof ClientPacketListener listener) {
            queue.scheduleIfPossible(listener, new Delivery(action));
        }
    }

    /** Never sent: only a place in the queue. Its type is there for the crash reports of the game. */
    private record Delivery(Runnable action) implements Packet<ClientGamePacketListener> {
        @Override
        public PacketType<? extends Packet<ClientGamePacketListener>> type() {
            return GamePacketTypes.CLIENTBOUND_LEVEL_CHUNK_WITH_LIGHT;
        }

        @Override
        public void handle(ClientGamePacketListener listener) {
            action.run();
        }
    }
}
