package oas.dreyka.boundlesscosmos.light;

import net.minecraft.world.level.ChunkPos;

/** The light engine of the server, able to tell when the work asked so far is done. */
public interface LightWaiting {
    void boundlesscosmos$afterWork(ChunkPos chunk, Runnable action);
}
