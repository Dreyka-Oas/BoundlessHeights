package oas.boundlessy.mixin;

import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import oas.boundlessy.light.CubeArrivals;
import oas.boundlessy.light.CubeLightEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On the server "this section has blocks" already travels to the light thread in order with every other light task, so a
 * loaded cube rides along with that message: it waits in a map and is lit when the message arrives.
 */
@Mixin(LevelLightEngine.class)
public abstract class LevelLightEngineMixin implements CubeArrivals {
    @Shadow
    @Final
    private LightEngine<?, ?> blockEngine;
    @Shadow
    @Final
    private LightEngine<?, ?> skyEngine;

    @Unique
    private final ConcurrentHashMap<Long, LevelChunkSection> boundlessy$arriving = new ConcurrentHashMap<>();

    @Override
    public void boundlessy$cubeLoaded(SectionPos pos, LevelChunkSection section) {
        boundlessy$arriving.put(pos.asLong(), section);
        ((LevelLightEngine) (Object) this).updateSectionStatus(pos, false);
    }

    @Inject(method = "updateSectionStatus", at = @At("TAIL"))
    private void boundlessy$lightArrival(SectionPos pos, boolean empty, CallbackInfo info) {
        LevelChunkSection section = boundlessy$arriving.isEmpty() ? null : boundlessy$arriving.remove(pos.asLong());
        if (section == null || empty) {
            return;
        }
        if (blockEngine != null) {
            ((CubeLightEngine) blockEngine).boundlessy$lightCube(pos, section);
        }
        if (skyEngine != null) {
            ((CubeLightEngine) skyEngine).boundlessy$lightCube(pos, section);
        }
    }
}
