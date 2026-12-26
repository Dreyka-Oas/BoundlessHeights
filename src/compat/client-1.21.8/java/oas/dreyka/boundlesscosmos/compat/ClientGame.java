package oas.dreyka.boundlesscosmos.compat;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;

/** What the client of Minecraft 1.21.8 and later calls differently from the others. */
public final class ClientGame {
    public static final String SKY_RENDERER = "net.minecraft.client.renderer.SkyRenderer";
    public static final String FOG_RENDERER = "net.minecraft.client.renderer.fog.FogRenderer";

    private ClientGame() {
    }

    /** A section got its first block or lost its last one. */
    public static void sectionChanged(ClientLevel level, SectionPos pos, boolean empty) {
        level.getChunkSource().onSectionEmptinessChanged(pos.x(), pos.y(), pos.z(), empty);
    }
}
