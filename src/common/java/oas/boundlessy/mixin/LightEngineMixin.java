package oas.boundlessy.mixin;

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
import oas.boundlessy.compat.Game;
import oas.boundlessy.light.CubeLightEngine;
import oas.boundlessy.light.LightStorage;
import oas.boundlessy.light.SkyStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Lights one loaded cube: its lamps, the sky above it, and the light waiting at its six sides. */
@Mixin(LightEngine.class)
public abstract class LightEngineMixin implements CubeLightEngine {
    /** Width of the sky map with one more column on each side. */
    @Unique
    private static final int BOUNDLESSY$SIZE = 18;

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
    public void boundlessy$lightCube(SectionPos pos, LevelChunkSection section) {
        LightStorage levels = (LightStorage) storage;
        if (!levels.boundlessy$stores(pos.asLong())) {
            return;
        }
        int[] sky = storage instanceof SkyStorage ? boundlessy$skyAround(pos) : null;
        boolean[] litSides = boundlessy$litSides(levels, pos);
        if (levels.boundlessy$layer(pos.asLong()).isEmpty() && !boundlessy$hasSources(pos, section, sky) && !boundlessy$any(litSides)) {
            return;
        }
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    long node = BlockPos.asLong(pos.minBlockX() + x, pos.minBlockY() + y, pos.minBlockZ() + z);
                    BlockState state = section.getBlockState(x, y, z);
                    if (sky != null && boundlessy$lightSource(levels, node, sky, x, pos.minBlockY() + y, z)) {
                        continue;
                    }
                    int emission = sky == null ? state.getLightEmission() : 0;
                    boundlessy$correct(levels, node, state, sky != null);
                    if (emission > 0) {
                        enqueueIncrease(node, LightEngine.QueueEntry.increaseLightFromEmission(emission, !state.canOcclude() || !state.useShapeForLightOcclusion()));
                    }
                    if (Game.lightDampening(state) < 15 && boundlessy$touches(litSides, x, y, z)) {
                        enqueueDecrease(node, LightEngine.QueueEntry.decreaseAllDirections(1));
                    }
                }
            }
        }
    }

    /** Before the cube was loaded, light may have crossed it as if it were air: take that light away. */
    @Unique
    private void boundlessy$correct(LightStorage levels, long node, BlockState state, boolean sky) {
        int old = levels.boundlessy$level(node);
        if (old > 0 && (Game.lightDampening(state) > 0 || state.useShapeForLightOcclusion() || sky && old == 15)) {
            levels.boundlessy$setLevel(node, 0);
            enqueueDecrease(node, LightEngine.QueueEntry.decreaseAllDirections(old));
        }
    }

    @Unique
    private boolean boundlessy$lightSource(LightStorage levels, long node, int[] sky, int x, int blockY, int z) {
        int index = (z + 1) * BOUNDLESSY$SIZE + x + 1;
        if (blockY < sky[index]) {
            return false;
        }
        if (levels.boundlessy$level(node) != 15) {
            levels.boundlessy$setLevel(node, 15);
        }
        boolean down = blockY == sky[index];
        boolean north = blockY < sky[index - BOUNDLESSY$SIZE];
        boolean south = blockY < sky[index + BOUNDLESSY$SIZE];
        boolean west = blockY < sky[index - 1];
        boolean east = blockY < sky[index + 1];
        if (down || north || south || west || east) {
            enqueueIncrease(node, LightEngine.QueueEntry.increaseSkySourceInDirections(down, north, south, west, east));
        }
        return true;
    }

    @Unique
    private static boolean boundlessy$hasSources(SectionPos pos, LevelChunkSection section, int[] sky) {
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
    private int[] boundlessy$skyAround(SectionPos pos) {
        int[] sky = new int[BOUNDLESSY$SIZE * BOUNDLESSY$SIZE];
        for (int z = -1; z <= 16; z++) {
            for (int x = -1; x <= 16; x++) {
                LightChunk chunk = chunkSource.getChunkForLighting(pos.x() + (x >> 4), pos.z() + (z >> 4));
                sky[(z + 1) * BOUNDLESSY$SIZE + x + 1] = chunk == null ? Integer.MIN_VALUE : chunk.getSkyLightSources().getLowestSourceY(x & 15, z & 15);
            }
        }
        return sky;
    }

    @Unique
    private static boolean[] boundlessy$litSides(LightStorage levels, SectionPos pos) {
        boolean[] lit = new boolean[6];
        for (Direction side : Direction.values()) {
            DataLayer layer = levels.boundlessy$layer(SectionPos.offset(pos.asLong(), side));
            lit[side.ordinal()] = layer != null && !layer.isEmpty();
        }
        return lit;
    }

    @Unique
    private static boolean boundlessy$any(boolean[] values) {
        for (boolean value : values) {
            if (value) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private static boolean boundlessy$touches(boolean[] sides, int x, int y, int z) {
        return y == 0 && sides[Direction.DOWN.ordinal()] || y == 15 && sides[Direction.UP.ordinal()]
            || z == 0 && sides[Direction.NORTH.ordinal()] || z == 15 && sides[Direction.SOUTH.ordinal()]
            || x == 0 && sides[Direction.WEST.ordinal()] || x == 15 && sides[Direction.EAST.ordinal()];
    }
}
