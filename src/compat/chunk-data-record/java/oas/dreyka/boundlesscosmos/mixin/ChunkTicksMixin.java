package oas.dreyka.boundlesscosmos.mixin;

import java.util.List;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.ticks.SavedTick;
import oas.dreyka.boundlesscosmos.cube.CubicChunk;
import oas.dreyka.boundlesscosmos.cube.CubicLevel;
import oas.dreyka.boundlesscosmos.cube.LevelCubes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Planned ticks of cubes are saved with the cubes, so the chunk leaves them out. */
@Mixin(LevelChunk.class)
public abstract class ChunkTicksMixin {
    @Shadow
    @Final
    private Level level;

    @Inject(method = "getTicksForSerialization", at = @At("RETURN"), cancellable = true)
    private void boundlesscosmos$leaveCubeTicksOut(long now, CallbackInfoReturnable<ChunkAccess.PackedTicks> info) {
        LevelCubes cubes = CubicLevel.of(level);
        if (cubes.isEnabled() && !((CubicChunk) this).boundlesscosmos$column().isEmpty()) {
            ChunkAccess.PackedTicks all = info.getReturnValue();
            info.setReturnValue(new ChunkAccess.PackedTicks(boundlesscosmos$normal(all.blocks(), cubes), boundlesscosmos$normal(all.fluids(), cubes)));
        }
    }

    @Unique
    private static <T> List<SavedTick<T>> boundlesscosmos$normal(List<SavedTick<T>> ticks, LevelCubes cubes) {
        return ticks.stream().filter(tick -> !cubes.isOutsideBlock(tick.pos().getY())).toList();
    }
}
