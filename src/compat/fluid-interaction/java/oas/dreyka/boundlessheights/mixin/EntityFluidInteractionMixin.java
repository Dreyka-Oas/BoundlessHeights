package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.CubicLevel;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Water and lava of the cubes push, drown and burn. */
@Mixin(EntityFluidInteraction.class)
public abstract class EntityFluidInteractionMixin {
    @Inject(method = "hasFluidAndLoaded", at = @At("HEAD"), cancellable = true)
    private static void boundlessheights$lookInCubes(Level level, int x0, int y0, int z0, int x1, int y1, int z1, CallbackInfoReturnable<Boolean> info) {
        LevelCubes cubes = CubicLevel.of(level);
        if (!cubes.isEnabled() || !cubes.isOutsideBlock(y0) && !cubes.isOutsideBlock(y1)) {
            return;
        }
        boolean fluid = false;
        for (int z = SectionPos.blockToSectionCoord(z0); z <= SectionPos.blockToSectionCoord(z1); z++) {
            for (int x = SectionPos.blockToSectionCoord(x0); x <= SectionPos.blockToSectionCoord(x1); x++) {
                if (!(level.getChunk(x, z, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
                    info.setReturnValue(false);
                    return;
                }
                for (int y = SectionPos.blockToSectionCoord(y0); y <= SectionPos.blockToSectionCoord(y1); y++) {
                    LevelChunkSection section = CubeColumn.of(chunk).section(y);
                    fluid |= section != null && section.hasFluid();
                }
            }
        }
        info.setReturnValue(fluid);
    }
}
