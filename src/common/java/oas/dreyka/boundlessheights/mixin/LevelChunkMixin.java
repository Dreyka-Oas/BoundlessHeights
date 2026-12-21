package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.CubicChunk;
import oas.dreyka.boundlessheights.cube.CubicLevel;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import oas.dreyka.boundlessheights.server.ServerCubes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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
    private CubeColumn boundlessheights$column;

    private LevelChunkMixin() {
        super(null, null, null, null, 0, null, null);
    }

    @Override
    public CubeColumn boundlessheights$column() {
        if (boundlessheights$column == null) {
            boundlessheights$column = new CubeColumn((LevelChunk) (Object) this, CubicLevel.of(level));
        }
        return boundlessheights$column;
    }

    @Unique
    private boolean boundlessheights$isCube(int y) {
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
        LevelChunkSection section = cubes.isEnabled() ? boundlessheights$column().section(cubes.minSection() + index) : null;
        return section == null ? cubes.nothing() : section;
    }

    @Override
    public boolean isYSpaceEmpty(int fromY, int toY) {
        return super.isYSpaceEmpty(fromY, toY)
            && !((boundlessheights$isCube(fromY) || boundlessheights$isCube(toY)) && (CubicLevel.of(level).ground().hasGround(ChunkPlace.x(getPos()), ChunkPlace.z(getPos())) || !boundlessheights$column().isEmpty()));
    }

    @Redirect(method = "getBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState boundlessheights$stateOfCube(Block air, BlockPos pos) {
        return boundlessheights$isCube(pos.getY())
            ? boundlessheights$column().state(pos.getX(), pos.getY(), pos.getZ())
            : air.defaultBlockState();
    }

    @Redirect(method = "getFluidState(III)Lnet/minecraft/world/level/material/FluidState;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/Fluid;defaultFluidState()Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState boundlessheights$fluidOfCube(Fluid empty, int x, int y, int z) {
        return boundlessheights$isCube(y) ? boundlessheights$column().fluid(x, y, z) : empty.defaultFluidState();
    }

    @Redirect(method = "setBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getSection(I)Lnet/minecraft/world/level/chunk/LevelChunkSection;"))
    private LevelChunkSection boundlessheights$sectionToChange(LevelChunk chunk, int index, BlockPos pos, BlockState state) {
        if (!boundlessheights$isCube(pos.getY())) {
            return chunk.getSection(index);
        }
        CubeColumn column = boundlessheights$column();
        int sectionY = SectionPos.blockToSectionCoord(pos.getY());
        LevelChunkSection section = column.section(sectionY);
        if (section != null) {
            return section;
        }
        return state.isAir() && column.stateOfMissing(sectionY).isAir() ? column.world().nothing() : column.sectionForWrite(sectionY);
    }

    @Redirect(method = "setBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState boundlessheights$change(LevelChunkSection section, int x, int y, int z, BlockState placed, BlockPos pos) {
        BlockState old = section.setBlockState(x, y, z, placed);
        if (old != placed && boundlessheights$isCube(pos.getY())) {
            CubeColumn column = boundlessheights$column();
            Cube cube = column.peek(SectionPos.blockToSectionCoord(pos.getY()));
            if (cube != null) {
                column.world().onChanged(column, cube, pos);
            }
        }
        return old;
    }

    @Inject(method = "replaceWithPacketData", at = @At("HEAD"))
    private void boundlessheights$startAgain(CallbackInfo info) {
        if (boundlessheights$column != null) {
            boundlessheights$column.clear();
        }
    }

    /** Last step of loading a chunk on a server. */
    @Inject(method = "registerTickContainerInLevel", at = @At("TAIL"))
    private void boundlessheights$loaded(ServerLevel world, CallbackInfo info) {
        ((ServerCubes) CubicLevel.of(world)).onLoaded((LevelChunk) (Object) this);
    }
}
