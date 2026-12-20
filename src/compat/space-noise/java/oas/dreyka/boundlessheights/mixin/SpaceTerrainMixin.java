package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import oas.dreyka.boundlessheights.planet.BoundedGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Past the edge of its planet, a world makes no ground, only what the planets of other mods have there. */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class SpaceTerrainMixin {
    @Inject(method = "fillFromNoise", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$leaveSpaceEmpty(CallbackInfoReturnable<CompletableFuture<ChunkAccess>> info, @Local(argsOnly = true) ChunkAccess chunk) {
        ChunkGenerator generator = (ChunkGenerator) (Object) this;
        if (BoundedGenerator.isSpace(generator, chunk.getPos())) {
            ((BoundedGenerator) generator).boundlessheights$ground().fillNormalRange(chunk);
            info.setReturnValue(CompletableFuture.completedFuture(chunk));
        }
    }

    @Inject(method = {"buildSurface", "applyCarvers"}, at = @At("HEAD"), cancellable = true)
    private void boundlessheights$carveNothing(CallbackInfo info, @Local(argsOnly = true) ChunkAccess chunk) {
        if (BoundedGenerator.isSpace((ChunkGenerator) (Object) this, chunk.getPos())) {
            info.cancel();
        }
    }
}
