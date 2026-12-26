package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.PlayerSpawnFinder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlesscosmos.cube.height.NormalRange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** New players appear on the ground, not on what others built in the sky above it. */
@Mixin(PlayerSpawnFinder.class)
public abstract class PlayerSpawnFinderMixin {
    @WrapOperation(method = {"getOverworldRespawnPos", "getLevelRespawnPos"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private static int boundlesscosmos$normalHeight(LevelChunk chunk, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        return NormalRange.highest(chunk, type, new BlockPos(x, original.call(chunk, type, x, z), z));
    }
}
