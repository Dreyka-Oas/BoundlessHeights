package oas.boundlessy.mixin;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.ticks.SavedTick;
import oas.boundlessy.cube.Cube;
import oas.boundlessy.cube.CubeColumn;
import oas.boundlessy.cube.CubicChunk;
import oas.boundlessy.cube.CubicLevel;
import oas.boundlessy.cube.LevelCubes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sends reads and writes outside the normal sections to the cubes.
 *
 * <p>Reads are caught on the "nothing here" branch of the game's own code, so blocks at normal heights cost nothing more.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin extends ChunkAccess implements CubicChunk {
    @Shadow
    @Final
    private Level level;

    @Unique
    private CubeColumn boundlessy$column;

    private LevelChunkMixin() {
        super(null, null, null, null, 0, null, null);
    }

    @Override
    public CubeColumn boundlessy$column() {
        if (boundlessy$column == null) {
            boundlessy$column = new CubeColumn((LevelChunk) (Object) this, CubicLevel.of(level));
        }
        return boundlessy$column;
    }

    @Unique
    private boolean boundlessy$isCube(int y) {
        LevelCubes cubes = CubicLevel.of(level);
        return cubes.isEnabled() && cubes.isOutsideBlock(y);
    }

    /** Index of a section counted from the lowest normal one: a cube when it is out of the game's own list. */
    @Override
    public LevelChunkSection getSection(int index) {
        LevelChunkSection[] normal = getSections();
        if (index >= 0 && index < normal.length) {
            return normal[index];
        }
        LevelCubes cubes = CubicLevel.of(level);
        LevelChunkSection section = cubes.isEnabled() ? boundlessy$column().section(cubes.minSection() + index) : null;
        return section == null ? cubes.nothing() : section;
    }

    @Override
    public boolean isYSpaceEmpty(int fromY, int toY) {
        return super.isYSpaceEmpty(fromY, toY)
            && !((boundlessy$isCube(fromY) || boundlessy$isCube(toY)) && (CubicLevel.of(level).floor() != null || !boundlessy$column().isEmpty()));
    }

    @Redirect(method = "getBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState boundlessy$stateOfCube(Block air, BlockPos pos) {
        return boundlessy$isCube(pos.getY())
            ? boundlessy$column().state(pos.getX(), pos.getY(), pos.getZ())
            : air.defaultBlockState();
    }

    @Redirect(method = "getFluidState(III)Lnet/minecraft/world/level/material/FluidState;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/Fluid;defaultFluidState()Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState boundlessy$fluidOfCube(Fluid empty, int x, int y, int z) {
        return boundlessy$isCube(y) ? boundlessy$column().fluid(x, y, z) : empty.defaultFluidState();
    }

    @Redirect(method = "setBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getSection(I)Lnet/minecraft/world/level/chunk/LevelChunkSection;"))
    private LevelChunkSection boundlessy$sectionToChange(LevelChunk chunk, int index, BlockPos pos, BlockState state, int flags) {
        if (!boundlessy$isCube(pos.getY())) {
            return chunk.getSection(index);
        }
        CubeColumn column = boundlessy$column();
        int sectionY = SectionPos.blockToSectionCoord(pos.getY());
        LevelChunkSection section = column.section(sectionY);
        if (section != null) {
            return section;
        }
        return state.isAir() && column.stateOfMissing(sectionY).isAir() ? column.world().nothing() : column.sectionForWrite(sectionY);
    }

    @Redirect(method = "setBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState boundlessy$change(LevelChunkSection section, int x, int y, int z, BlockState placed, BlockPos pos, BlockState state, int flags) {
        BlockState old = section.setBlockState(x, y, z, placed);
        if (old != placed && boundlessy$isCube(pos.getY())) {
            CubeColumn column = boundlessy$column();
            Cube cube = column.peek(SectionPos.blockToSectionCoord(pos.getY()));
            if (cube != null) {
                column.world().onChanged(column, cube, pos);
            }
        }
        return old;
    }

    @Inject(method = "getTicksForSerialization", at = @At("RETURN"), cancellable = true)
    private void boundlessy$leaveCubeTicksOut(long now, CallbackInfoReturnable<ChunkAccess.PackedTicks> info) {
        if (boundlessy$column != null && !boundlessy$column.isEmpty()) {
            ChunkAccess.PackedTicks all = info.getReturnValue();
            info.setReturnValue(new ChunkAccess.PackedTicks(boundlessy$normalTicks(all.blocks()), boundlessy$normalTicks(all.fluids())));
        }
    }

    @Unique
    private <T> List<SavedTick<T>> boundlessy$normalTicks(List<SavedTick<T>> ticks) {
        return ticks.stream().filter(tick -> !boundlessy$isCube(tick.pos().getY())).toList();
    }

    @Inject(method = "replaceWithPacketData", at = @At("HEAD"))
    private void boundlessy$startAgain(CallbackInfo info) {
        if (boundlessy$column != null) {
            boundlessy$column.clear();
        }
    }
}
