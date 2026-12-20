package oas.dreyka.boundlessheights.compat;

import net.minecraft.client.multiplayer.ClientLevel;

/** What the client of Minecraft 1.21.8 and later calls differently from the others. */
public final class ClientGame {
    public static final String SKY_RENDERER = "net.minecraft.client.renderer.SkyRenderer";
    public static final String FOG_RENDERER = "net.minecraft.client.renderer.fog.FogRenderer";

    private ClientGame() {
    }

    /** A section got its first block or lost its last one. */
    public static void sectionChanged(ClientLevel level, int x, int y, int z, boolean empty) {
        level.getChunkSource().onSectionEmptinessChanged(x, y, z, empty);
    }
}
