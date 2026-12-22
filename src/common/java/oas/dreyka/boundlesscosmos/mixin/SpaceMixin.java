package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import oas.dreyka.boundlesscosmos.planet.BoundedGenerator;
import oas.dreyka.boundlesscosmos.planet.WorldGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Past the edge of its planet, a world makes neither plants nor buildings. */
@Mixin(ChunkGenerator.class)
public abstract class SpaceMixin implements BoundedGenerator {
    @Unique
    private volatile WorldGround boundlesscosmos$ground;

    @Override
    public WorldGround boundlesscosmos$ground() {
        return boundlesscosmos$ground;
    }

    @Override
    public void boundlesscosmos$setGround(WorldGround ground) {
        boundlesscosmos$ground = ground;
    }

    @Inject(method = {"applyBiomeDecoration", "createReferences"}, at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$keepSpaceEmpty(CallbackInfo info, @Local(argsOnly = true) ChunkAccess chunk) {
        if (BoundedGenerator.isSpace((ChunkGenerator) (Object) this, chunk.getPos())) {
            info.cancel();
        }
    }
}
