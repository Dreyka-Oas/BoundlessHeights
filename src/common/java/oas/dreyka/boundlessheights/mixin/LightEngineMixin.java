package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import net.minecraft.world.level.lighting.LightEngine;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.light.CubeLightEngine;
import oas.dreyka.boundlessheights.light.LightStorage;
import oas.dreyka.boundlessheights.light.LitSides;
import oas.dreyka.boundlessheights.light.sky.SkyEdges;
import oas.dreyka.boundlessheights.light.sky.SkyStorage;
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
    private static final int BOUNDLESS_HEIGHTS$BLOCKS = 16 * 16 * 16;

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
    public void boundlessheights$lightCube(SectionPos pos, LevelChunkSection section) {
        LightStorage levels = (LightStorage) storage;
        if (!levels.boundlessheights$stores(pos.asLong())) {
            return;
        }
        SkyEdges sky = storage instanceof SkyStorage ? boundlessheights$skyAround(pos) : null;
        LitSides litSides = new LitSides(levels, pos);
        if (levels.boundlessheights$layer(pos.asLong()).isEmpty() && !boundlessheights$hasSources(pos, section, sky) && !litSides.any()) {
            return;
        }
        for (int i = 0; i < BOUNDLESS_HEIGHTS$BLOCKS; i++) {
            int x = i & 15;
            int y = i >> 8;
            int z = i >> 4 & 15;
            long node = BlockPos.asLong(pos.minBlockX() + x, pos.minBlockY() + y, pos.minBlockZ() + z);
            BlockState state = section.getBlockState(x, y, z);
            if (sky != null && boundlessheights$lightSource(levels, node, sky, x, pos.minBlockY() + y, z)) {
                continue;
            }
            int emission = sky == null ? state.getLightEmission() : 0;
            boundlessheights$correct(levels, node, state, sky != null);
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
    private void boundlessheights$lightMade(CallbackInfoReturnable<Integer> info) {
        if (storage instanceof SkyStorage levels) {
            for (long node : levels.boundlessheights$takeMade()) {
                if (levels.boundlessheights$stores(node)) {
                    boundlessheights$joinNeighbors(levels, SectionPos.of(node));
                }
            }
        }
    }

    @Unique
    private void boundlessheights$joinNeighbors(LightStorage levels, SectionPos pos) {
        SkyEdges sky = boundlessheights$skyAround(pos);
        LitSides litSides = new LitSides(levels, pos);
        for (int i = 0; i < BOUNDLESS_HEIGHTS$BLOCKS; i++) {
            int x = i & 15;
            int y = i >> 8;
            int z = i >> 4 & 15;
            long node = BlockPos.asLong(pos.minBlockX() + x, pos.minBlockY() + y, pos.minBlockZ() + z);
            if (!boundlessheights$lightSource(levels, node, sky, x, pos.minBlockY() + y, z) && litSides.touches(x, y, z)) {
                enqueueDecrease(node, LightEngine.QueueEntry.decreaseAllDirections(1));
            }
        }
    }

    /** Before the cube was loaded, light may have crossed it as if it were air: take that light away. */
    @Unique
    private void boundlessheights$correct(LightStorage levels, long node, BlockState state, boolean sky) {
        int old = levels.boundlessheights$level(node);
        if (old > 0 && (Game.lightDampening(state) > 0 || state.useShapeForLightOcclusion() || sky && old == 15)) {
            levels.boundlessheights$setLevel(node, 0);
            enqueueDecrease(node, LightEngine.QueueEntry.decreaseAllDirections(old));
        }
    }

    @Unique
    private boolean boundlessheights$lightSource(LightStorage levels, long node, SkyEdges sky, int x, int blockY, int z) {
        if (blockY < sky.at(x, z)) {
            return false;
        }
        if (levels.boundlessheights$level(node) != 15) {
            levels.boundlessheights$setLevel(node, 15);
        }
        long spread = sky.spreadFrom(x, blockY, z);
        if (spread != 0) {
            enqueueIncrease(node, spread);
        }
        return true;
    }

    @Unique
    private static boolean boundlessheights$hasSources(SectionPos pos, LevelChunkSection section, SkyEdges sky) {
        return sky == null ? section.maybeHas(state -> state.getLightEmission() > 0) : sky.reaches(pos.maxBlockY());
    }

    @Unique
    private SkyEdges boundlessheights$skyAround(SectionPos pos) {
        return new SkyEdges((x, z) -> {
            LightChunk chunk = chunkSource.getChunkForLighting(x, z);
            return chunk == null ? null : chunk.getSkyLightSources();
        }, pos.x(), pos.z());
    }
}
