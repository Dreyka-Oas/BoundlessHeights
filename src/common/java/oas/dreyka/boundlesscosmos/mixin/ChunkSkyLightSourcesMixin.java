package oas.dreyka.boundlesscosmos.mixin;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import oas.dreyka.boundlesscosmos.cube.scan.SkyScan;
import oas.dreyka.boundlesscosmos.light.sky.WideSky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Once a chunk has cubes, how far the sky reaches down is read from them. */
@Mixin(ChunkSkyLightSources.class)
public abstract class ChunkSkyLightSourcesMixin implements WideSky {
    @Unique
    private volatile CubeColumn boundlesscosmos$column;

    @Override
    public void boundlesscosmos$follow(CubeColumn column) {
        boundlesscosmos$column = column;
    }

    @Override
    public int[] boundlesscosmos$edges() {
        CubeColumn column = boundlesscosmos$column;
        return column == null ? null : column.sky();
    }

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$updateWide(BlockGetter level, int x, int y, int z, CallbackInfoReturnable<Boolean> info) {
        if (boundlesscosmos$edges() != null) {
            info.setReturnValue(SkyScan.update(boundlesscosmos$column, x, y, z));
        }
    }

    @Inject(method = "getLowestSourceY", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$wideLowest(int x, int z, CallbackInfoReturnable<Integer> info) {
        int[] edges = boundlesscosmos$edges();
        if (edges != null) {
            info.setReturnValue(edges[x + z * 16]);
        }
    }

    @Inject(method = "getHighestLowestSourceY", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$wideHighest(CallbackInfoReturnable<Integer> info) {
        int[] edges = boundlesscosmos$edges();
        if (edges != null) {
            int highest = Integer.MIN_VALUE;
            for (int edge : edges) {
                highest = Math.max(highest, edge);
            }
            info.setReturnValue(highest);
        }
    }
}
