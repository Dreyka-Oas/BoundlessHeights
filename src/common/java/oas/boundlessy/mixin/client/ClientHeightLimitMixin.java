package oas.boundlessy.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.multiplayer.ClientLevel;
import oas.boundlessy.compat.ClientGame;
import oas.boundlessy.compat.Names;
import oas.boundlessy.cube.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No black sky, void fog or missing rain drops below the normal bottom of the world. */
@Mixin(value = ClientLevel.class, targets = {ClientGame.SKY_RENDERER, ClientGame.FOG_RENDERER})
public abstract class ClientHeightLimitMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = Names.MIN_Y), require = 0)
    private static int boundlessy$lowest(int normal) {
        return Heights.lowest(normal);
    }
}
