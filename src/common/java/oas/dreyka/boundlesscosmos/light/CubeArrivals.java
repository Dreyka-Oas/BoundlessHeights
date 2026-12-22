package oas.dreyka.boundlesscosmos.light;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Added to the light engine of a world: tells it about a loaded cube, from the world thread. */
public interface CubeArrivals {
    void boundlesscosmos$cubeLoaded(SectionPos pos, LevelChunkSection section);
}
