package oas.boundlessy.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import oas.boundlessy.compat.Game;
import oas.boundlessy.net.HelloMessage;
import oas.boundlessy.net.Network;

/** Fabric entry point shared by the client and the dedicated server: greets the clients while they log in. */
public final class BoundlessYFabric implements ModInitializer {
    static final ResourceLocation HELLO = Game.id(HelloMessage.KIND.name());

    @Override
    public void onInitialize() {
        Network.setSender((player, message) -> {
            FriendlyByteBuf output = PacketByteBufs.create();
            message.write(output);
            ServerPlayNetworking.send(player, Game.id(message.kind().name()), output);
        });
        ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) -> sender.sendPacket(HELLO, PacketByteBufs.empty()));
        ServerLoginNetworking.registerGlobalReceiver(HELLO, (server, handler, understood, answer, synchronizer, sender) -> {
            if (!understood) {
                handler.disconnect(Network.missingMod());
            }
        });
    }
}
