package oas.dreyka.boundlessheights.net.message;

import net.minecraft.network.FriendlyByteBuf;

/** Something the server tells a client that has the mod. */
public interface Message {
    MessageKind<?> kind();

    void write(FriendlyByteBuf output);
}
