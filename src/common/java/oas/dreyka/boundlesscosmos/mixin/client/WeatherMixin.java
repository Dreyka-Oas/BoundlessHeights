package oas.dreyka.boundlesscosmos.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlesscosmos.api.Planets;
import oas.dreyka.boundlesscosmos.api.Surroundings;
import oas.dreyka.boundlesscosmos.planet.place.PlaceRain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Players see and hear the weather of the planet they are on. */
@Mixin(Level.class)
public abstract class WeatherMixin {
    @ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
    private float boundlesscosmos$rainOfPlace(float normal) {
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        if (!((Object) this instanceof ClientLevel level) || viewer == null || viewer.level() != level) {
            return normal;
        }
        Surroundings place = Planets.at(level, viewer.getBlockX(), viewer.getBlockY(), viewer.getBlockZ());
        if (place != null) {
            return place.rain(level, normal);
        }
        return PlaceRain.underClouds(level, viewer.getY()) ? normal : 0;
    }
}
