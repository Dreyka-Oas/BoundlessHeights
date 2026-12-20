package oas.boundlessy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import oas.boundlessy.gen.DeepGenerator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** New ground has no bedrock floor where the rock goes on below. */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class TerrainMixin {
    @Shadow
    @Final
    private Holder<NoiseGeneratorSettings> settings;

    @ModifyReturnValue(
        method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;",
        at = @At("RETURN"))
    private ChunkAccess boundlessy$openFloor(ChunkAccess chunk) {
        BlockState rock = DeepGenerator.rockUnder(settings);
        if (rock == null) {
            return chunk;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = chunk.getMinY(); y < chunk.getMinY() + 5; y++) {
            for (int i = 0; i < 256; i++) {
                pos.set(chunk.getPos().getMinBlockX() + (i & 15), y, chunk.getPos().getMinBlockZ() + (i >> 4));
                if (chunk.getBlockState(pos).is(Blocks.BEDROCK)) {
                    chunk.setBlockState(pos, rock, 0);
                }
            }
        }
        return chunk;
    }
}
