package oas.boundlessy.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import oas.boundlessy.cube.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No black sky, void fog or missing rain drops below the normal bottom of the world. */
@Mixin({ClientLevel.class, SkyRenderer.class, FogRenderer.class})
public abstract class ClientHeightLimitMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "getMinY()I"), require = 0)
    private static int boundlessy$lowest(int normal) {
        return Heights.lowest(normal);
    }
}
