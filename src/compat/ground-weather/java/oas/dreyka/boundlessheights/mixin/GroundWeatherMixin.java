package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlessheights.planet.place.PlaceRain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Snow piles up and cauldrons fill with the weather of the planet they are on. */
@Mixin(ServerLevel.class)
public abstract class GroundWeatherMixin {
    @ModifyExpressionValue(method = "tickPrecipitation", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;isRaining()Z"))
    private boolean boundlessheights$rainOfPlace(boolean raining, BlockPos column) {
        ServerLevel level = (ServerLevel) (Object) this;
        return PlaceRain.falls(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column), raining);
    }
}
