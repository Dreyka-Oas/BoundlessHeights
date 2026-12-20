package oas.boundlessy.light;

import net.minecraft.world.level.chunk.DataLayer;

/** Added to the game's light storage: opens the few protected methods the cubes need. */
public interface LightStorage {
    boolean boundlessy$stores(long sectionNode);

    int boundlessy$level(long blockNode);

    void boundlessy$setLevel(long blockNode, int level);

    DataLayer boundlessy$layer(long sectionNode);
}
