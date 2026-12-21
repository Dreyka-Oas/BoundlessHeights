package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.scan.HeightScan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Under a pane of glass placed very high, the game would look for the ground one block at a time. */
@Mixin(MapItem.class)
public abstract class MapItemMixin {
    @WrapOperation(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int boundlessheights$highestDrawn(LevelChunk chunk, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        int height = original.call(chunk, type, x, z);
        if (height <= CubeColumn.of(chunk).world().maxY()) {
            return height;
        }
        BlockPos pos = new BlockPos(x, height, z);
        return HeightScan.highest(chunk, x, z, height, state -> state.getMapColor(chunk.getLevel(), pos) != MapColor.NONE);
    }
}
