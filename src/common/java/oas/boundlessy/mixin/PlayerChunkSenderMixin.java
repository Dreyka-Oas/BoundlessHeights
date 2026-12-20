package oas.boundlessy.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.boundlessy.cube.CubicLevel;
import oas.boundlessy.server.ServerCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A chunk sent again starts from nothing on the client, so its cubes must be sent again too. */
@Mixin(PlayerChunkSender.class)
public abstract class PlayerChunkSenderMixin {
    @Inject(method = "sendChunk", at = @At("HEAD"))
    private static void boundlessy$sendCubesAgain(ServerGamePacketListenerImpl connection, ServerLevel level, LevelChunk chunk, CallbackInfo info) {
        ((ServerCubes) CubicLevel.of(level)).forgetColumn(connection.player, chunk.getPos());
    }
}
