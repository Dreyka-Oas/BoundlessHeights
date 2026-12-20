package oas.boundlessy.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import oas.boundlessy.cube.CubicLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The void starts under what was built, not at the bottom of the normal range. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyExpressionValue(method = "checkBelowWorld", at = @At(value = "INVOKE", target = "getMinY()I"))
    private int boundlessy$voidHeight(int normal) {
        Entity entity = (Entity) (Object) this;
        if (entity.getY() >= normal - 64) {
            return normal;
        }
        Level level = entity.level();
        return CubicLevel.of(level).voidHeight(entity.chunkPosition().x(), entity.chunkPosition().z());
    }
}
