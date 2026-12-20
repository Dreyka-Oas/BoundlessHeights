package oas.dreyka.boundlessheights.mixin;

import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import oas.dreyka.boundlessheights.light.CubeArrivals;
import oas.dreyka.boundlessheights.light.CubeLightEngine;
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
    private final ConcurrentHashMap<Long, LevelChunkSection> boundlessheights$arriving = new ConcurrentHashMap<>();

    @Override
    public void boundlessheights$cubeLoaded(SectionPos pos, LevelChunkSection section) {
        boundlessheights$arriving.put(pos.asLong(), section);
        ((LevelLightEngine) (Object) this).updateSectionStatus(pos, false);
    }

    @Inject(method = "updateSectionStatus", at = @At("TAIL"))
    private void boundlessheights$lightArrival(SectionPos pos, boolean empty, CallbackInfo info) {
        LevelChunkSection section = boundlessheights$arriving.isEmpty() ? null : boundlessheights$arriving.remove(pos.asLong());
        if (section == null || empty) {
            return;
        }
        if (blockEngine != null) {
            ((CubeLightEngine) blockEngine).boundlessheights$lightCube(pos, section);
        }
        if (skyEngine != null) {
            ((CubeLightEngine) skyEngine).boundlessheights$lightCube(pos, section);
        }
    }
}
