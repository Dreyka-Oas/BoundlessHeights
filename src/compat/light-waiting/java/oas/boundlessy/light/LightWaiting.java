package oas.boundlessy.light;

import net.minecraft.world.level.ChunkPos;

/** The light engine of the server, able to tell when the work asked so far is done. */
public interface LightWaiting {
    void boundlessy$afterWork(ChunkPos chunk, Runnable action);
}
