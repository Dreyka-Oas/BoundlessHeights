package oas.dreyka.boundlessheights.light;

import net.minecraft.world.level.chunk.DataLayer;

/** Added to the game's light storage: opens the few protected methods the cubes need. */
public interface LightStorage {
    boolean boundlessheights$stores(long sectionNode);

    int boundlessheights$level(long blockNode);

    void boundlessheights$setLevel(long blockNode, int level);

    DataLayer boundlessheights$layer(long sectionNode);

    /** The layer of a section, made if needed, about to be changed; null where the section keeps no light. */
    DataLayer boundlessheights$layerToWrite(long sectionNode);

    void boundlessheights$enable(long zeroNode, boolean enabled);
}
