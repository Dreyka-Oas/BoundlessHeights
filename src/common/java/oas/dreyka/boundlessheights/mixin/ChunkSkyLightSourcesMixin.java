package oas.dreyka.boundlessheights.mixin;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import oas.dreyka.boundlessheights.cube.ColumnScan;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.light.WideSky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Once a chunk has cubes, how far the sky reaches down is read from them. */
@Mixin(ChunkSkyLightSources.class)
public abstract class ChunkSkyLightSourcesMixin implements WideSky {
    @Unique
    private volatile CubeColumn boundlessheights$column;

    @Override
    public void boundlessheights$follow(CubeColumn column) {
        boundlessheights$column = column;
    }

    @Override
    public int[] boundlessheights$edges() {
        CubeColumn column = boundlessheights$column;
        return column == null ? null : column.sky();
    }

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$updateWide(BlockGetter level, int x, int y, int z, CallbackInfoReturnable<Boolean> info) {
        if (boundlessheights$edges() != null) {
            info.setReturnValue(ColumnScan.updateSky(boundlessheights$column, x, y, z));
        }
    }

    @Inject(method = "getLowestSourceY", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$wideLowest(int x, int z, CallbackInfoReturnable<Integer> info) {
        int[] edges = boundlessheights$edges();
        if (edges != null) {
            info.setReturnValue(edges[x + z * 16]);
        }
    }

    @Inject(method = "getHighestLowestSourceY", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$wideHighest(CallbackInfoReturnable<Integer> info) {
        int[] edges = boundlessheights$edges();
        if (edges != null) {
            int highest = Integer.MIN_VALUE;
            for (int edge : edges) {
                highest = Math.max(highest, edge);
            }
            info.setReturnValue(highest);
        }
    }
}
