package oas.dreyka.boundlessheights.mixin;

import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.server.ServerCubes;
import org.apache.commons.lang3.mutable.MutableObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A chunk sent again starts from nothing on the client, so its cubes must be sent again too. */
@Mixin(ChunkMap.class)
public abstract class ChunkSendingMixin {
    @Inject(method = "playerLoadedChunk", at = @At("HEAD"))
    private void boundlessheights$sendCubesAgain(ServerPlayer player, MutableObject<ClientboundLevelChunkWithLightPacket> packet, LevelChunk chunk, CallbackInfo info) {
        ((ServerCubes) CubeColumn.of(chunk).world()).forgetColumn(player, chunk.getPos());
    }
}
