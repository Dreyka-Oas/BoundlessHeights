package oas.dreyka.boundlesscosmos.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import oas.dreyka.boundlesscosmos.client.air.ClientNight;
import oas.dreyka.boundlesscosmos.compat.NightColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Where there is no air the sky, the stars and the light are those of midnight. */
@Mixin(ClientLevel.class)
public abstract class NightSkyMixin {
    private static final float SKY_LIGHT_STRENGTH = 0.24F;
    private static final float STARS = 0.5F;
    private static final float SUN_UNDERFOOT = 180.0F;
    private static final float MOON_OVERHEAD = 0.0F;

    @ModifyReturnValue(method = "addEnvironmentAttributeLayers", at = @At("RETURN"))
    private EnvironmentAttributeSystem.Builder boundlesscosmos$night(EnvironmentAttributeSystem.Builder builder) {
        atNight(builder, EnvironmentAttributes.SKY_COLOR, NightColors.SKY);
        atNight(builder, EnvironmentAttributes.FOG_COLOR, NightColors.SKY);
        atNight(builder, EnvironmentAttributes.SUNRISE_SUNSET_COLOR, NightColors.SUNSET);
        atNight(builder, EnvironmentAttributes.SKY_LIGHT_COLOR, NightColors.SKY_LIGHT);
        atNight(builder, EnvironmentAttributes.SKY_LIGHT_FACTOR, SKY_LIGHT_STRENGTH);
        atNight(builder, EnvironmentAttributes.STAR_BRIGHTNESS, STARS);
        atNight(builder, EnvironmentAttributes.SUN_ANGLE, SUN_UNDERFOOT);
        atNight(builder, EnvironmentAttributes.MOON_ANGLE, MOON_OVERHEAD);
        return builder;
    }

    private static <T> void atNight(EnvironmentAttributeSystem.Builder builder, EnvironmentAttribute<T> attribute, T night) {
        builder.addTimeBasedLayer(attribute, (value, tick) -> ClientNight.is() ? night : value);
    }
}
