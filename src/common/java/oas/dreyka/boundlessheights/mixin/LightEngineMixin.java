package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import net.minecraft.world.level.lighting.LightEngine;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.light.CubeLightEngine;
import oas.dreyka.boundlessheights.light.LightStorage;
import oas.dreyka.boundlessheights.light.SkyStorage;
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
    /** Width of the sky map with one more column on each side. */
    @Unique
    private static final int BOUNDLESS_HEIGHTS$SIZE = 18;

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
        int[] sky = storage instanceof SkyStorage ? boundlessheights$skyAround(pos) : null;
        boolean[] litSides = boundlessheights$litSides(levels, pos);
        if (levels.boundlessheights$layer(pos.asLong()).isEmpty() && !boundlessheights$hasSources(pos, section, sky) && !boundlessheights$any(litSides)) {
            return;
        }
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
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
                    if (Game.lightDampening(state) < 15 && boundlessheights$touches(litSides, x, y, z)) {
                        enqueueDecrease(node, LightEngine.QueueEntry.decreaseAllDirections(1));
                    }
                }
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
        int[] sky = boundlessheights$skyAround(pos);
        boolean[] litSides = boundlessheights$litSides(levels, pos);
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    long node = BlockPos.asLong(pos.minBlockX() + x, pos.minBlockY() + y, pos.minBlockZ() + z);
                    if (!boundlessheights$lightSource(levels, node, sky, x, pos.minBlockY() + y, z) && boundlessheights$touches(litSides, x, y, z)) {
                        enqueueDecrease(node, LightEngine.QueueEntry.decreaseAllDirections(1));
                    }
                }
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
    private boolean boundlessheights$lightSource(LightStorage levels, long node, int[] sky, int x, int blockY, int z) {
        int index = (z + 1) * BOUNDLESS_HEIGHTS$SIZE + x + 1;
        if (blockY < sky[index]) {
            return false;
        }
        if (levels.boundlessheights$level(node) != 15) {
            levels.boundlessheights$setLevel(node, 15);
        }
        boolean down = blockY == sky[index];
        boolean north = blockY < sky[index - BOUNDLESS_HEIGHTS$SIZE];
        boolean south = blockY < sky[index + BOUNDLESS_HEIGHTS$SIZE];
        boolean west = blockY < sky[index - 1];
        boolean east = blockY < sky[index + 1];
        if (down || north || south || west || east) {
            enqueueIncrease(node, LightEngine.QueueEntry.increaseSkySourceInDirections(down, north, south, west, east));
        }
        return true;
    }

    @Unique
    private static boolean boundlessheights$hasSources(SectionPos pos, LevelChunkSection section, int[] sky) {
        if (sky == null) {
            return section.maybeHas(state -> state.getLightEmission() > 0);
        }
        for (int edge : sky) {
            if (edge <= pos.maxBlockY()) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private int[] boundlessheights$skyAround(SectionPos pos) {
        int[] sky = new int[BOUNDLESS_HEIGHTS$SIZE * BOUNDLESS_HEIGHTS$SIZE];
        for (int z = -1; z <= 16; z++) {
            for (int x = -1; x <= 16; x++) {
                LightChunk chunk = chunkSource.getChunkForLighting(pos.x() + (x >> 4), pos.z() + (z >> 4));
                sky[(z + 1) * BOUNDLESS_HEIGHTS$SIZE + x + 1] = chunk == null ? Integer.MIN_VALUE : chunk.getSkyLightSources().getLowestSourceY(x & 15, z & 15);
            }
        }
        return sky;
    }

    @Unique
    private static boolean[] boundlessheights$litSides(LightStorage levels, SectionPos pos) {
        boolean[] lit = new boolean[6];
        for (Direction side : Direction.values()) {
            DataLayer layer = levels.boundlessheights$layer(SectionPos.offset(pos.asLong(), side));
            lit[side.ordinal()] = layer != null && !layer.isEmpty();
        }
        return lit;
    }

    @Unique
    private static boolean boundlessheights$any(boolean[] values) {
        for (boolean value : values) {
            if (value) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private static boolean boundlessheights$touches(boolean[] sides, int x, int y, int z) {
        return y == 0 && sides[Direction.DOWN.ordinal()] || y == 15 && sides[Direction.UP.ordinal()]
            || z == 0 && sides[Direction.NORTH.ordinal()] || z == 15 && sides[Direction.SOUTH.ordinal()]
            || x == 0 && sides[Direction.WEST.ordinal()] || x == 15 && sides[Direction.EAST.ordinal()];
    }
}
