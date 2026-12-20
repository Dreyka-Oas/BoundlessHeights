package oas.boundlessy.mixin;

import java.util.function.Predicate;
import net.minecraft.util.BitStorage;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.boundlessy.compat.Game;
import oas.boundlessy.cube.ColumnScan;
import oas.boundlessy.cube.CubicChunk;
import oas.boundlessy.cube.WideHeightmap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Once a chunk has cubes, its heights come from a wide array; the game's packed ones keep the nearest value that fits. */
@Mixin(Heightmap.class)
public abstract class HeightmapMixin implements WideHeightmap {
    @Shadow
    @Final
    private BitStorage data;
    @Shadow
    @Final
    private Predicate<BlockState> isOpaque;
    @Shadow
    @Final
    private ChunkAccess chunk;

    @Unique
    private volatile int[] boundlessy$wide;

    @Override
    public int[] boundlessy$wide() {
        return boundlessy$wide;
    }

    @Override
    public void boundlessy$setWide(int[] heights) {
        boundlessy$wide = heights;
    }

    @Override
    public boolean boundlessy$isOpaque(BlockState state) {
        return isOpaque.test(state);
    }

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void boundlessy$updateWide(int x, int y, int z, BlockState state, CallbackInfoReturnable<Boolean> info) {
        int[] heights = boundlessy$wide;
        if (heights != null && chunk instanceof CubicChunk cubic) {
            boolean changed = ColumnScan.updateHeight(cubic.boundlessy$column(), this, x, y, z, state);
            if (changed) {
                int index = x + z * 16;
                data.set(index, Math.max(0, Math.min(heights[index] - Game.minY(chunk), chunk.getHeight())));
            }
            info.setReturnValue(changed);
        }
    }

    @Inject(method = "getFirstAvailable(I)I", at = @At("HEAD"), cancellable = true)
    private void boundlessy$wideHeight(int index, CallbackInfoReturnable<Integer> info) {
        int[] heights = boundlessy$wide;
        if (heights != null) {
            info.setReturnValue(heights[index]);
        }
    }
}
