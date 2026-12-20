package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import oas.dreyka.boundlessheights.planet.BoundedGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No village or temple starts past the edge of the planet. */
@Mixin(ChunkGenerator.class)
public abstract class SpaceStructuresMixin {
    @Inject(method = "createStructures", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$buildNothing(CallbackInfoReturnable<CompletableFuture<ChunkAccess>> info, @Local(argsOnly = true) ChunkAccess chunk) {
        if (BoundedGenerator.isSpace((ChunkGenerator) (Object) this, chunk.getPos())) {
            info.setReturnValue(CompletableFuture.completedFuture(chunk));
        }
    }
}
