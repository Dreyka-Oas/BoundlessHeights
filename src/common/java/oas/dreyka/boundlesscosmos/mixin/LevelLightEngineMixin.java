package oas.dreyka.boundlesscosmos.mixin;

import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import oas.dreyka.boundlesscosmos.light.CubeArrivals;
import oas.dreyka.boundlesscosmos.light.CubeLightEngine;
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
    private final ConcurrentHashMap<Long, LevelChunkSection> boundlesscosmos$arriving = new ConcurrentHashMap<>();

    @Override
    public void boundlesscosmos$cubeLoaded(SectionPos pos, LevelChunkSection section) {
        boundlesscosmos$arriving.put(pos.asLong(), section);
        ((LevelLightEngine) (Object) this).updateSectionStatus(pos, false);
    }

    @Inject(method = "updateSectionStatus", at = @At("TAIL"))
    private void boundlesscosmos$lightArrival(SectionPos pos, boolean empty, CallbackInfo info) {
        LevelChunkSection section = boundlesscosmos$arriving.isEmpty() ? null : boundlesscosmos$arriving.remove(pos.asLong());
        if (section == null || empty) {
            return;
        }
        if (blockEngine != null) {
            ((CubeLightEngine) blockEngine).boundlesscosmos$lightCube(pos, section);
        }
        if (skyEngine != null) {
            ((CubeLightEngine) skyEngine).boundlesscosmos$lightCube(pos, section);
        }
    }
}
