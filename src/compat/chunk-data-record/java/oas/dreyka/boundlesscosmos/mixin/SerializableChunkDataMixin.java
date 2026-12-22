package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import oas.dreyka.boundlesscosmos.storage.ColumnIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Adds the list of cubes to the chunk file, and leaves out of it what the cubes save themselves. */
@Mixin(SerializableChunkData.class)
public abstract class SerializableChunkDataMixin {
    @Unique
    private CompoundTag boundlesscosmos$index;

    @ModifyReturnValue(method = "copyOf", at = @At("RETURN"))
    private static SerializableChunkData boundlesscosmos$copyIndex(SerializableChunkData data, ServerLevel level, ChunkAccess chunk) {
        if (chunk instanceof LevelChunk full) {
            ((SerializableChunkDataMixin) (Object) data).boundlesscosmos$index = ColumnIndex.write(CubeColumn.of(full));
        }
        return data;
    }

    @ModifyExpressionValue(method = "copyOf", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getBlockEntitiesPos()Ljava/util/Set;"))
    private static Set<BlockPos> boundlesscosmos$leaveCubesOut(Set<BlockPos> positions, ServerLevel level, ChunkAccess chunk) {
        if (!(chunk instanceof LevelChunk full) || CubeColumn.of(full).isEmpty()) {
            return positions;
        }
        Set<BlockPos> normal = new HashSet<>(positions);
        normal.removeIf(pos -> CubeColumn.of(full).world().isOutsideBlock(pos.getY()));
        return normal;
    }

    @ModifyReturnValue(method = "write", at = @At("RETURN"))
    private CompoundTag boundlesscosmos$writeIndex(CompoundTag tag) {
        if (boundlesscosmos$index != null) {
            tag.put(ColumnIndex.KEY, boundlesscosmos$index);
        }
        return tag;
    }

    @ModifyReturnValue(method = "parse", at = @At("RETURN"))
    private static SerializableChunkData boundlesscosmos$parseIndex(SerializableChunkData data, @Local(argsOnly = true) CompoundTag tag) {
        if (data != null) {
            ((SerializableChunkDataMixin) (Object) data).boundlesscosmos$index = tag.get(ColumnIndex.KEY) instanceof CompoundTag index ? index : null;
        }
        return data;
    }

    @ModifyReturnValue(method = "read", at = @At("RETURN"))
    private ProtoChunk boundlesscosmos$readIndex(ProtoChunk chunk) {
        if (boundlesscosmos$index != null && chunk instanceof ImposterProtoChunk full) {
            ColumnIndex.read(CubeColumn.of(full.getWrapped()), boundlesscosmos$index);
        }
        return chunk;
    }
}
