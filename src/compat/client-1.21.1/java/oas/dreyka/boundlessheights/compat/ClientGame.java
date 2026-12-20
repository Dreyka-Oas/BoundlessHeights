package oas.dreyka.boundlessheights.compat;

import net.minecraft.client.multiplayer.ClientLevel;

/** What the client of Minecraft 1.21.1 calls differently from the others. */
public final class ClientGame {
    public static final String SKY_RENDERER = "net.minecraft.client.renderer.LevelRenderer";
    public static final String FOG_RENDERER = "net.minecraft.client.renderer.FogRenderer";
    /** Method of the grid of sections that finds the one holding a block. */
    public static final String GRID_SEARCH = "getRenderSectionAt";
    public static final String VISIBLE_SECTIONS = "net.minecraft.client.renderer.SectionOcclusionGraph";

    private ClientGame() {
    }

    /** A section got its first block or lost its last one. */
    public static void sectionChanged(ClientLevel level, int x, int y, int z, boolean empty) {
        level.setSectionDirtyWithNeighbors(x, y, z);
    }
}
