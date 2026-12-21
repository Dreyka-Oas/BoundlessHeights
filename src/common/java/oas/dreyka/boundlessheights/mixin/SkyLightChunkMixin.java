package oas.dreyka.boundlessheights.mixin;

import java.util.Objects;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.light.sky.SkyChunkLight;
import oas.dreyka.boundlessheights.light.sky.SkyEdges;
import oas.dreyka.boundlessheights.light.sky.SkyQueue;
import oas.dreyka.boundlessheights.light.sky.SkyStorage;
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
    private SkyQueue boundlessheights$engine() {
        return (SkyQueue) (Object) this;
    }

    @Unique
    private ChunkSkyLightSources boundlessheights$sources(int chunkX, int chunkZ) {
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
            int lowestOpen = SectionPos.blockToSectionCoord(boundlessheights$sources(chunkX, chunkZ).getHighestLowestSourceY() - 1) + 1;
            SkyChunkLight.fillOpen(boundlessheights$engine().boundlessheights$layers(), chunkX, chunkZ, lowestOpen);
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
        SkyStorage layers = boundlessheights$engine().boundlessheights$layers();
        layers.boundlessheights$enable(SectionPos.getZeroNode(chunkX, chunkZ), true);
        new SkyChunkLight(boundlessheights$engine(), new SkyEdges(this::boundlessheights$sources, chunkX, chunkZ)).lightDown(chunkX, chunkZ);
    }
}
