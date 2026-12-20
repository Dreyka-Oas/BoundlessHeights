package oas.boundlessy.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import oas.boundlessy.cube.CubicLevel;
import oas.boundlessy.server.ServerCubes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game keeps one list of changes per normal section; changes in cubes go to their own list. */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @Inject(method = "blockChanged", at = @At("HEAD"), cancellable = true)
    private void boundlessy$cubeChanged(BlockPos pos, CallbackInfo info) {
        if (((ServerCubes) CubicLevel.of(level)).blockChanged(pos)) {
            info.cancel();
        }
    }

    @Inject(method = "onLightUpdate", at = @At("HEAD"))
    private void boundlessy$cubeLightChanged(LightLayer layer, SectionPos pos, CallbackInfo info) {
        ServerCubes cubes = (ServerCubes) CubicLevel.of(level);
        if (cubes != null && cubes.isOutside(pos.y())) {
            level.getServer().execute(() -> cubes.lightChanged(pos));
        }
    }
}
