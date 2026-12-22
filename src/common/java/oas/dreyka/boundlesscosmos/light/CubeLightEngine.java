package oas.dreyka.boundlesscosmos.light;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Added to both light engines: light a cube that was just loaded, as the game does for a whole new chunk. */
public interface CubeLightEngine {
    /** Light thread only. The section must already be known to the engine. */
    void boundlesscosmos$lightCube(SectionPos pos, LevelChunkSection section);
}
