package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.MinecraftServer;
import oas.dreyka.boundlessheights.cube.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The bits given to the height are taken from X and Z: the world border stops where positions still fit. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @ModifyReturnValue(method = "getAbsoluteMaxWorldSize", at = @At("RETURN"))
    private int boundlessheights$smallerWorld(int size) {
        return Math.min(size, WidePos.LIMIT - 16);
    }
}
