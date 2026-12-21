package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.MinecraftServer;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The largest world size of the game, its default, means "no limit"; a smaller one chosen by the server is kept. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Unique
    private static final int BOUNDLESSHEIGHTS$LARGEST = 29999984;

    @ModifyReturnValue(method = "getAbsoluteMaxWorldSize", at = @At("RETURN"))
    private int boundlessheights$largerWorld(int size) {
        return size >= BOUNDLESSHEIGHTS$LARGEST ? WidePos.LIMIT - 16 : size;
    }
}
