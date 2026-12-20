package oas.dreyka.boundlessheights.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.audio.Listener;
import com.mojang.blaze3d.audio.ListenerTransform;
import net.minecraft.world.phys.Vec3;
import oas.dreyka.boundlessheights.client.SoundOrigin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Moves the point all sounds are placed from along with the player's ears. */
@Mixin(Listener.class)
public abstract class ListenerMixin {
    @Shadow
    private ListenerTransform transform;

    @WrapOperation(method = {"setTransform", "update"}, at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/AL10;alListener3f(IFFF)V", remap = false))
    private void boundlessheights$listenNear(int kind, float x, float y, float z, Operation<Void> original) {
        Vec3 near = SoundOrigin.follow(transform.position());
        original.call(kind, (float) near.x, (float) near.y, (float) near.z);
    }
}
