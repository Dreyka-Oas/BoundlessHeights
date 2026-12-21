package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import oas.dreyka.boundlessheights.planet.place.PlaceRain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Snow piles up and cauldrons fill with the weather of the planet they are on. */
@Mixin(ServerLevel.class)
public abstract class GroundWeatherMixin {
    /** The second question about rain of this method: the first one is for lightning. */
    @ModifyVariable(method = "tickChunk", at = @At(value = "LOAD", ordinal = 1), ordinal = 0)
    private boolean boundlessheights$rainOfPlace(boolean raining, @Local(ordinal = 0) BlockPos top) {
        return PlaceRain.falls((ServerLevel) (Object) this, top, raining);
    }
}
