package oas.dreyka.boundlesscosmos.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import net.minecraft.world.level.lighting.LightEngine;
import oas.dreyka.boundlesscosmos.compat.Game;
import oas.dreyka.boundlesscosmos.light.CubeLightEngine;
import oas.dreyka.boundlesscosmos.light.LightStorage;
import oas.dreyka.boundlesscosmos.light.LitSides;
import oas.dreyka.boundlesscosmos.light.sky.SkyEdges;
import oas.dreyka.boundlesscosmos.light.sky.SkyStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lights one loaded cube: its lamps, the sky above it, and the light waiting at its six sides. */
@Mixin(LightEngine.class)
public abstract class LightEngineMixin implements CubeLightEngine {
    /** Blocks of one section, counted by x, then z, then y. */
    @Unique
    private static final int BOUNDLESS_COSMOS$BLOCKS = 16 * 16 * 16;

    @Shadow
    @Final
    protected LightChunkGetter chunkSource;
    @Shadow
    @Final
    protected LayerLightSectionStorage<?> storage;

    @Shadow
    protected abstract void enqueueDecrease(long fromNode, long decreaseData);

    @Shadow
    protected abstract void enqueueIncrease(long fromNode, long increaseData);

    @Override
    public void boundlesscosmos$lightCube(SectionPos pos, LevelChunkSection section) {
        LightStorage levels = (LightStorage) storage;
        if (!levels.boundlesscosmos$stores(pos.asLong())) {
            return;
        }
        SkyEdges sky = storage instanceof SkyStorage ? boundlesscosmos$skyAround(pos) : null;
        LitSides litSides = new LitSides(levels, pos);
        if (levels.boundlesscosmos$layer(pos.asLong()).isEmpty() && !boundlesscosmos$hasSources(pos, section, sky) && !litSides.any()) {
            return;
        }
        for (int i = 0; i < BOUNDLESS_COSMOS$BLOCKS; i++) {
            int x = i & 15;
            int y = i >> 8;
            int z = i >> 4 & 15;
            long node = BlockPos.asLong(pos.minBlockX() + x, pos.minBlockY() + y, pos.minBlockZ() + z);
            BlockState state = section.getBlockState(x, y, z);
            if (sky != null && boundlesscosmos$lightSource(levels, node, sky, x, pos.minBlockY() + y, z)) {
                continue;
            }
            int emission = sky == null ? state.getLightEmission() : 0;
            boundlesscosmos$correct(levels, node, state, sky != null);
            if (emission > 0) {
                enqueueIncrease(node, LightEngine.QueueEntry.increaseLightFromEmission(emission, !state.canOcclude() || !state.useShapeForLightOcclusion()));
            }
            if (Game.lightDampening(state) < 15 && litSides.touches(x, y, z)) {
                enqueueDecrease(node, LightEngine.QueueEntry.decreaseAllDirections(1));
            }
        }
    }

    /** A section made under a roof starts dark: lets in the light around it, and sends its own to its darker neighbours. */
    @Inject(method = "runLightUpdates", at = @At("HEAD"))
    private void boundlesscosmos$lightMade(CallbackInfoReturnable<Integer> info) {
        if (storage instanceof SkyStorage levels) {
            for (long node : levels.boundlesscosmos$takeMade()) {
                if (levels.boundlesscosmos$stores(node)) {
                    boundlesscosmos$joinNeighbors(levels, SectionPos.of(node));
                }
            }
        }
    }

    @Unique
    private void boundlesscosmos$joinNeighbors(LightStorage levels, SectionPos pos) {
        SkyEdges sky = boundlesscosmos$skyAround(pos);
        LitSides litSides = new LitSides(levels, pos);
        for (int i = 0; i < BOUNDLESS_COSMOS$BLOCKS; i++) {
            int x = i & 15;
            int y = i >> 8;
            int z = i >> 4 & 15;
            long node = BlockPos.asLong(pos.minBlockX() + x, pos.minBlockY() + y, pos.minBlockZ() + z);
            if (!boundlesscosmos$lightSource(levels, node, sky, x, pos.minBlockY() + y, z) && litSides.touches(x, y, z)) {
                enqueueDecrease(node, LightEngine.QueueEntry.decreaseAllDirections(1));
            }
        }
    }

    /** Before the cube was loaded, light may have crossed it as if it were air: take that light away. */
    @Unique
    private void boundlesscosmos$correct(LightStorage levels, long node, BlockState state, boolean sky) {
        int old = levels.boundlesscosmos$level(node);
        if (old > 0 && (Game.lightDampening(state) > 0 || state.useShapeForLightOcclusion() || sky && old == 15)) {
            levels.boundlesscosmos$setLevel(node, 0);
            enqueueDecrease(node, LightEngine.QueueEntry.decreaseAllDirections(old));
        }
    }

    @Unique
    private boolean boundlesscosmos$lightSource(LightStorage levels, long node, SkyEdges sky, int x, int blockY, int z) {
        if (blockY < sky.at(x, z)) {
            return false;
        }
        if (levels.boundlesscosmos$level(node) != 15) {
            levels.boundlesscosmos$setLevel(node, 15);
        }
        long spread = sky.spreadFrom(x, blockY, z);
        if (spread != 0) {
            enqueueIncrease(node, spread);
        }
        return true;
    }

    @Unique
    private static boolean boundlesscosmos$hasSources(SectionPos pos, LevelChunkSection section, SkyEdges sky) {
        return sky == null ? section.maybeHas(state -> state.getLightEmission() > 0) : sky.reaches(pos.maxBlockY());
    }

    @Unique
    private SkyEdges boundlesscosmos$skyAround(SectionPos pos) {
        return new SkyEdges((x, z) -> {
            LightChunk chunk = chunkSource.getChunkForLighting(x, z);
            return chunk == null ? null : chunk.getSkyLightSources();
        }, pos.x(), pos.z());
    }
}
