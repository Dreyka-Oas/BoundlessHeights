package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.storage.ColumnIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Adds the list of cubes to the chunk file, and leaves out of it what the cubes save themselves. */
@Mixin(ChunkSerializer.class)
public abstract class ChunkSerializerMixin {
    @ModifyExpressionValue(method = "write", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getBlockEntitiesPos()Ljava/util/Set;"))
    private static Set<BlockPos> boundlessheights$leaveCubesOut(Set<BlockPos> positions, ServerLevel level, ChunkAccess chunk) {
        if (!(chunk instanceof LevelChunk full) || CubeColumn.of(full).isEmpty()) {
            return positions;
        }
        Set<BlockPos> normal = new HashSet<>(positions);
        normal.removeIf(pos -> CubeColumn.of(full).world().isOutsideBlock(pos.getY()));
        return normal;
    }

    @ModifyReturnValue(method = "write", at = @At("RETURN"))
    private static CompoundTag boundlessheights$writeIndex(CompoundTag tag, ServerLevel level, ChunkAccess chunk) {
        if (!(chunk instanceof LevelChunk full)) {
            return tag;
        }
        CubeColumn column = CubeColumn.of(full);
        CompoundTag index = ColumnIndex.write(column);
        if (index != null) {
            tag.put(ColumnIndex.KEY, index);
        }
        if (!column.isEmpty()) {
            boundlessheights$leaveTicksOut(tag, "block_ticks", column);
            boundlessheights$leaveTicksOut(tag, "fluid_ticks", column);
        }
        return tag;
    }

    @Unique
    private static void boundlessheights$leaveTicksOut(CompoundTag tag, String name, CubeColumn column) {
        if (tag.get(name) instanceof ListTag ticks) {
            ticks.removeIf(tick -> column.world().isOutsideBlock(((CompoundTag) tick).getInt("y")));
        }
    }

    @ModifyReturnValue(method = "read", at = @At("RETURN"))
    private static ProtoChunk boundlessheights$readIndex(ProtoChunk chunk, @Local(argsOnly = true) CompoundTag tag) {
        if (chunk instanceof ImposterProtoChunk full && tag.get(ColumnIndex.KEY) instanceof CompoundTag index) {
            ColumnIndex.read(CubeColumn.of(full.getWrapped()), index);
        }
        return chunk;
    }
}
