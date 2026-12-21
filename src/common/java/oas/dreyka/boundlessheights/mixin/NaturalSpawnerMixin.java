package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Creatures also appear in the loaded cubes, each section having the same chance. */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @ModifyReturnValue(method = "getRandomPosWithin", at = @At("RETURN"))
    private static BlockPos boundlessheights$spreadOverCubes(BlockPos pos, Level level, LevelChunk chunk) {
        CubeColumn column = CubeColumn.of(chunk);
        if (column.isEmpty()) {
            return pos;
        }
        int pick = level.getRandom().nextInt(column.cubes().size() + chunk.getSectionsCount());
        for (Cube cube : column.cubes()) {
            if (pick-- == 0) {
                return pos.atY(SectionPos.sectionToBlockCoord(cube.y(), level.getRandom().nextInt(16)));
            }
        }
        return pos;
    }

    @ModifyExpressionValue(
        method = "spawnCategoryForChunk",
        at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private static int boundlessheights$lowest(int normal) {
        return Heights.lowest(normal);
    }
}
