package oas.dreyka.boundlesscosmos.mixin;

import oas.dreyka.boundlesscosmos.api.Planets;
import oas.dreyka.boundlesscosmos.example.BallPlanet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers the test planets the same way on every loader. A real mod calls {@link Planets#register} as it starts. */
@Mixin(value = Planets.class, remap = false)
public abstract class ExamplePlanetsMixin {
    @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
    private static void boundlesscosmos$addExamples(CallbackInfo info) {
        BallPlanet.registerAll();
    }
}
