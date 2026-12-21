package oas.dreyka.boundlessheights.planet;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;

/** Added to the game's terrain generators: they learn where their planet ends. */
public interface BoundedGenerator {
    WorldGround boundlessheights$ground();

    void boundlessheights$setGround(WorldGround ground);

    /** True where the world itself makes nothing, because it is past the edge of its planet. */
    static boolean isSpace(ChunkGenerator generator, ChunkPos chunk) {
        WorldGround ground = ((BoundedGenerator) generator).boundlessheights$ground();
        return ground != null && !ground.home().hasChunk(ChunkPlace.x(chunk), ChunkPlace.z(chunk));
    }
}
