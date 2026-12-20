package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chests and signs of the cubes travel with their cube; the game's own packet has no room for their height. */
@Mixin(ClientboundLevelChunkPacketData.class)
public abstract class ChunkPacketDataMixin {
    @ModifyExpressionValue(
        method = "<init>(Lnet/minecraft/world/level/chunk/LevelChunk;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getBlockEntities()Ljava/util/Map;"))
    private Map<BlockPos, BlockEntity> boundlessheights$leaveCubesOut(Map<BlockPos, BlockEntity> entities, LevelChunk chunk) {
        if (CubeColumn.of(chunk).isEmpty()) {
            return entities;
        }
        Map<BlockPos, BlockEntity> normal = new HashMap<>(entities);
        normal.keySet().removeIf(pos -> CubeColumn.of(chunk).world().isOutsideBlock(pos.getY()));
        return normal;
    }
}
