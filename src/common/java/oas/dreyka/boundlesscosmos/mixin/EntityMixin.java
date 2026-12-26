package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlesscosmos.compat.Names;
import oas.dreyka.boundlesscosmos.cube.pos.ChunkPlace;
import oas.dreyka.boundlesscosmos.cube.CubicLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The void starts under what was built, not at the bottom of the normal range. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    /** The game itself waits this many blocks under the bottom before the void hurts. */
    @Unique
    private static final int BOUNDLESSCOSMOS$VOID_MARGIN = 64;

    @ModifyExpressionValue(method = "checkBelowWorld", at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false))
    private int boundlesscosmos$voidHeight(int normal) {
        Entity entity = (Entity) (Object) this;
        if (entity.getY() >= normal - BOUNDLESSCOSMOS$VOID_MARGIN) {
            return normal;
        }
        Level level = entity.level();
        return CubicLevel.of(level).voidHeight(ChunkPlace.x(entity.chunkPosition()), ChunkPlace.z(entity.chunkPosition()));
    }
}
