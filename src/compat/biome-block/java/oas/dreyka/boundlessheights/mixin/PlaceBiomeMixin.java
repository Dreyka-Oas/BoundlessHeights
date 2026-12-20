package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import oas.dreyka.boundlessheights.cube.CubicLevel;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Each planet, and the space between them, has its own biome: temperature, weather, colours, creatures.
 *
 * <p>The game's own answer is written again here: calling the one of LevelReader breaks on Forge, whose Mixin turns it into
 * a call that Java refuses.
 */
@Mixin(Level.class)
public abstract class PlaceBiomeMixin implements LevelReader {
    @Override
    public Holder<Biome> getBiome(int x, int y, int z) {
        Holder<Biome> own = CubicLevel.of((Level) (Object) this).ground().biome(x, y, z);
        if (own != null) {
            return own;
        }
        ChunkAccess chunk = getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z), ChunkStatus.BIOMES, false);
        return chunk == null ? getUncachedBiome(x, y, z) : chunk.getBiome(x, y, z);
    }
}
