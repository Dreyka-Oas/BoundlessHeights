package oas.dreyka.boundlesscosmos.mixin;

import java.util.Objects;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import oas.dreyka.boundlesscosmos.cube.pos.ChunkPlace;
import oas.dreyka.boundlesscosmos.light.sky.SkyChunkLight;
import oas.dreyka.boundlesscosmos.light.sky.SkyEdges;
import oas.dreyka.boundlesscosmos.light.sky.SkyQueue;
import oas.dreyka.boundlesscosmos.light.sky.SkyStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Lights a whole chunk as the game does, but only through its stored sections, top down. */
@Mixin(SkyLightEngine.class)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class SkyLightChunkMixin extends LightEngine {
    @Shadow
    @Final
    private ChunkSkyLightSources emptyChunkSources;

    private SkyLightChunkMixin() {
        super(null, null);
    }

    @Shadow
    private ChunkSkyLightSources getChunkSources(int chunkX, int chunkZ) {
        throw new AssertionError();
    }

    @Unique
    private SkyQueue boundlesscosmos$engine() {
        return (SkyQueue) (Object) this;
    }

    @Unique
    private ChunkSkyLightSources boundlesscosmos$sources(int chunkX, int chunkZ) {
        return Objects.requireNonNullElse(getChunkSources(chunkX, chunkZ), emptyChunkSources);
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Override
    @Overwrite
    public void setLightEnabled(ChunkPos pos, boolean enable) {
        super.setLightEnabled(pos, enable);
        if (enable) {
            int chunkX = ChunkPlace.x(pos);
            int chunkZ = ChunkPlace.z(pos);
            int lowestOpen = SectionPos.blockToSectionCoord(boundlesscosmos$sources(chunkX, chunkZ).getHighestLowestSourceY() - 1) + 1;
            SkyChunkLight.fillOpen(boundlesscosmos$engine().boundlesscosmos$layers(), chunkX, chunkZ, lowestOpen);
        }
    }

    /**
     * @author Dreyka Oas
     * @reason Jump over empty sections
     */
    @Override
    @Overwrite
    public void propagateLightSources(ChunkPos pos) {
        int chunkX = ChunkPlace.x(pos);
        int chunkZ = ChunkPlace.z(pos);
        SkyStorage layers = boundlesscosmos$engine().boundlesscosmos$layers();
        layers.boundlesscosmos$enable(SectionPos.getZeroNode(chunkX, chunkZ), true);
        new SkyChunkLight(boundlesscosmos$engine(), new SkyEdges(this::boundlesscosmos$sources, chunkX, chunkZ)).lightDown(chunkX, chunkZ);
    }
}
