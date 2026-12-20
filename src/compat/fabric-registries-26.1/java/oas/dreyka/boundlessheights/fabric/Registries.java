package oas.dreyka.boundlessheights.fabric;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;

/** Where Fabric API for 26.1 and later declares the messages sent to clients. */
final class Registries {
    private Registries() {
    }

    static PayloadTypeRegistry<FriendlyByteBuf> beforeGame() {
        return PayloadTypeRegistry.clientboundConfiguration();
    }

    static PayloadTypeRegistry<RegistryFriendlyByteBuf> inGame() {
        return PayloadTypeRegistry.clientboundPlay();
    }
}
