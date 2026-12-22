package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import oas.dreyka.boundlesscosmos.cube.CubicLevel;
import oas.dreyka.boundlesscosmos.server.ServerCubes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A creature is shown only to players close enough in height too. */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class TrackedEntityMixin {
    @Shadow
    @Final
    private Entity entity;

    @ModifyExpressionValue(method = "updatePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;broadcastToPlayer(Lnet/minecraft/server/level/ServerPlayer;)Z"))
    private boolean boundlesscosmos$closeInHeight(boolean shown, ServerPlayer player) {
        return shown && CubicLevel.of(entity.level()) instanceof ServerCubes cubes
            && Math.abs(player.getY() - entity.getY()) <= cubes.life().verticalSight();
    }
}
