package oas.dreyka.boundlesscosmos.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.PalettedContainer;
import oas.dreyka.boundlesscosmos.cube.Cube;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blocks of a chunk copied for the threads that build the picture: its cubes are copied too, and never change after. */
@Mixin(targets = "net.minecraft.client.renderer.chunk.RenderChunk")
public abstract class RenderChunkMixin {
    @Unique
    private Int2ObjectMap<PalettedContainer<BlockState>> boundlesscosmos$cubes = Int2ObjectMaps.emptyMap();
    @Unique
    private CubeColumn boundlesscosmos$column;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void boundlesscosmos$copyCubes(LevelChunk chunk, CallbackInfo info) {
        CubeColumn column = CubeColumn.of(chunk);
        if (chunk instanceof EmptyLevelChunk || !column.world().isEnabled()) {
            return;
        }
        boundlesscosmos$column = column;
        if (!column.isEmpty()) {
            Int2ObjectMap<PalettedContainer<BlockState>> copies = new Int2ObjectOpenHashMap<>();
            for (Cube cube : column.cubes()) {
                copies.put(cube.y(), cube.section().getStates().copy());
            }
            boundlesscosmos$cubes = copies;
        }
    }

    @ModifyExpressionValue(method = "getBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState boundlesscosmos$stateOfCube(BlockState normal, BlockPos pos) {
        int sectionY = SectionPos.blockToSectionCoord(pos.getY());
        if (boundlesscosmos$column == null || !boundlesscosmos$column.world().isOutside(sectionY)) {
            return normal;
        }
        PalettedContainer<BlockState> copy = boundlesscosmos$cubes.get(sectionY);
        return copy == null ? boundlesscosmos$column.stateOfMissing(sectionY) : copy.get(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }
}
