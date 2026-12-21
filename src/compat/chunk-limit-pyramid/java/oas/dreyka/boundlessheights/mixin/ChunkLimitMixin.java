package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game makes no chunk past 33 million blocks; the last one is now where positions stop. */
@Mixin(ChunkPyramid.class)
public abstract class ChunkLimitMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/SectionPos;blockToSectionCoord(I)I"))
    private static int boundlessheights$lastChunk(int normal) {
        return WidePos.SECTION_LIMIT;
    }
}
