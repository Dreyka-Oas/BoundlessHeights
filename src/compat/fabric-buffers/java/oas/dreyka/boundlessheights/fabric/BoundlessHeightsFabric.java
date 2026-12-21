package oas.dreyka.boundlessheights.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.net.message.HelloMessage;
import oas.dreyka.boundlessheights.net.Network;

/** Fabric entry point shared by the client and the dedicated server: greets the clients while they log in. */
public final class BoundlessHeightsFabric implements ModInitializer {
    static final ResourceLocation HELLO = Game.id(HelloMessage.KIND.name());

    @Override
    public void onInitialize() {
        Settings.register();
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
