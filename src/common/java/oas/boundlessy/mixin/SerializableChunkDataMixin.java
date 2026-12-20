package oas.boundlessy.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import oas.boundlessy.cube.CubeColumn;
import oas.boundlessy.server.ColumnIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Adds the list of cubes to the chunk file, and leaves out of it what the cubes save themselves. */
@Mixin(SerializableChunkData.class)
public abstract class SerializableChunkDataMixin {
    @Unique
    private CompoundTag boundlessy$index;

    @ModifyReturnValue(method = "copyOf", at = @At("RETURN"))
    private static SerializableChunkData boundlessy$copyIndex(SerializableChunkData data, ServerLevel level, ChunkAccess chunk) {
        if (chunk instanceof LevelChunk full) {
            ((SerializableChunkDataMixin) (Object) data).boundlessy$index = ColumnIndex.write(CubeColumn.of(full));
        }
        return data;
    }

    @ModifyExpressionValue(method = "copyOf", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getBlockEntitiesPos()Ljava/util/Set;"))
    private static Set<BlockPos> boundlessy$leaveCubesOut(Set<BlockPos> positions, ServerLevel level, ChunkAccess chunk) {
        if (!(chunk instanceof LevelChunk full) || CubeColumn.of(full).isEmpty()) {
            return positions;
        }
        Set<BlockPos> normal = new HashSet<>(positions);
        normal.removeIf(pos -> CubeColumn.of(full).world().isOutsideBlock(pos.getY()));
        return normal;
    }

    @ModifyReturnValue(method = "write", at = @At("RETURN"))
    private CompoundTag boundlessy$writeIndex(CompoundTag tag) {
        if (boundlessy$index != null) {
            tag.put(ColumnIndex.KEY, boundlessy$index);
        }
        return tag;
    }

    @ModifyReturnValue(method = "parse", at = @At("RETURN"))
    private static SerializableChunkData boundlessy$parseIndex(SerializableChunkData data, LevelHeightAccessor height, PalettedContainerFactory factory, CompoundTag tag) {
        if (data != null) {
            ((SerializableChunkDataMixin) (Object) data).boundlessy$index = tag.getCompound(ColumnIndex.KEY).orElse(null);
        }
        return data;
    }

    @ModifyReturnValue(method = "read", at = @At("RETURN"))
    private ProtoChunk boundlessy$readIndex(ProtoChunk chunk) {
        if (boundlessy$index != null && chunk instanceof ImposterProtoChunk full) {
            ColumnIndex.read(CubeColumn.of(full.getWrapped()), boundlessy$index);
        }
        return chunk;
    }
}
