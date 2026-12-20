package oas.dreyka.boundlessheights.mixin;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import oas.dreyka.boundlessheights.planet.BoundedGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No animal is born in space along with the chunk. */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class SpaceAnimalsMixin {
    @Inject(method = "spawnOriginalMobs", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$keepSpaceEmpty(WorldGenRegion region, CallbackInfo info) {
        if (BoundedGenerator.isSpace((ChunkGenerator) (Object) this, region.getCenter())) {
            info.cancel();
        }
    }
}
