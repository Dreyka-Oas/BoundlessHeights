package oas.boundlessy.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.chunk.SectionCopy;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.PalettedContainer;
import oas.boundlessy.cube.Cube;
import oas.boundlessy.cube.CubeColumn;
import oas.boundlessy.cube.LevelCubes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blocks copied for the threads that build the picture: a cube, or solid floor where nothing was sent yet. */
@Mixin(SectionCopy.class)
public abstract class SectionCopyMixin {
    @Shadow
    @Final
    @Mutable
    private PalettedContainer<BlockState> section;

    @Unique
    private BlockState boundlessy$missing;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void boundlessy$copyCube(LevelChunk chunk, int sectionIndex, CallbackInfo info) {
        CubeColumn column = CubeColumn.of(chunk);
        LevelCubes cubes = column.world();
        int sectionY = cubes.minSection() + sectionIndex;
        if (chunk instanceof EmptyLevelChunk || !cubes.isEnabled() || !cubes.isOutside(sectionY)) {
            return;
        }
        Cube cube = column.peek(sectionY);
        if (cube == null) {
            boundlessy$missing = column.stateOfMissing(sectionY);
        } else if (!cube.section().hasOnlyAir()) {
            section = cube.section().getStates().copy();
        }
    }

    @ModifyExpressionValue(method = "getBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState boundlessy$floor(BlockState air) {
        return boundlessy$missing == null ? air : boundlessy$missing;
    }
}
