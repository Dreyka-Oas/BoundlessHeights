package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import oas.dreyka.boundlesscosmos.planet.place.Breathing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game and its spawners place no creature where it could not breathe; eggs and commands still do. */
@Mixin(SpawnPlacements.class)
public abstract class SpawnPlacementsMixin {
    @ModifyReturnValue(method = "checkSpawnRules", at = @At("RETURN"))
    private static boolean boundlesscosmos$needsAir(boolean allowed, @Local(argsOnly = true) EntityType<?> type,
        @Local(argsOnly = true) ServerLevelAccessor level, @Local(argsOnly = true) BlockPos pos) {
        return allowed && Breathing.canLive(level.getLevel(), type, pos);
    }
}
