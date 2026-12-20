package oas.dreyka.boundlessheights.mixin;

import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.example.BallPlanet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers the test planets the same way on every loader. A real mod calls {@link Planets#register} as it starts. */
@Mixin(value = Planets.class, remap = false)
public abstract class ExamplePlanetsMixin {
    @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
    private static void boundlessheights$addExamples(CallbackInfo info) {
        BallPlanet.registerAll();
    }
}
