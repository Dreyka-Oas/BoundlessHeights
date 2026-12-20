package oas.boundlessy.mixin;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import oas.boundlessy.cube.ColumnScan;
import oas.boundlessy.cube.CubeColumn;
import oas.boundlessy.light.WideSky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Once a chunk has cubes, how far the sky reaches down is read from them. */
@Mixin(ChunkSkyLightSources.class)
public abstract class ChunkSkyLightSourcesMixin implements WideSky {
    @Unique
    private volatile CubeColumn boundlessy$column;

    @Override
    public void boundlessy$follow(CubeColumn column) {
        boundlessy$column = column;
    }

    @Unique
    private int[] boundlessy$edges() {
        CubeColumn column = boundlessy$column;
        return column == null ? null : column.sky();
    }

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void boundlessy$updateWide(BlockGetter level, int x, int y, int z, CallbackInfoReturnable<Boolean> info) {
        if (boundlessy$edges() != null) {
            info.setReturnValue(ColumnScan.updateSky(boundlessy$column, x, y, z));
        }
    }

    @Inject(method = "getLowestSourceY", at = @At("HEAD"), cancellable = true)
    private void boundlessy$wideLowest(int x, int z, CallbackInfoReturnable<Integer> info) {
        int[] edges = boundlessy$edges();
        if (edges != null) {
            info.setReturnValue(edges[x + z * 16]);
        }
    }

    @Inject(method = "getHighestLowestSourceY", at = @At("HEAD"), cancellable = true)
    private void boundlessy$wideHighest(CallbackInfoReturnable<Integer> info) {
        int[] edges = boundlessy$edges();
        if (edges != null) {
            int highest = Integer.MIN_VALUE;
            for (int edge : edges) {
                highest = Math.max(highest, edge);
            }
            info.setReturnValue(highest);
        }
    }
}
