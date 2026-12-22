package oas.dreyka.boundlesscosmos.light;

import net.minecraft.world.level.chunk.DataLayer;

/** Added to the game's light storage: opens the few protected methods the cubes need. */
public interface LightStorage {
    boolean boundlesscosmos$stores(long sectionNode);

    int boundlesscosmos$level(long blockNode);

    void boundlesscosmos$setLevel(long blockNode, int level);

    DataLayer boundlesscosmos$layer(long sectionNode);

    /** The layer of a section, made if needed, about to be changed; null where the section keeps no light. */
    DataLayer boundlesscosmos$layerToWrite(long sectionNode);

    void boundlesscosmos$enable(long zeroNode, boolean enabled);
}
