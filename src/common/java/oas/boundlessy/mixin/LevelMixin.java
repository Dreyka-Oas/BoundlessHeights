package oas.boundlessy.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import oas.boundlessy.BoundlessY;
import oas.boundlessy.compat.Game;
import oas.boundlessy.cube.CubicLevel;
import oas.boundlessy.cube.LevelCubes;
import oas.boundlessy.cube.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives each world its cubes and lets blocks exist far outside the normal height range. */
@Mixin(Level.class)
public abstract class LevelMixin implements CubicLevel, LevelHeightAccessor {
    @Unique
    private LevelCubes boundlessy$cubes;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void boundlessy$createCubes(CallbackInfo info) {
        boundlessy$cubes = BoundlessY.createCubes((Level) (Object) this);
    }

    @Override
    public LevelCubes boundlessy$cubes() {
        return boundlessy$cubes;
    }

    /** Not declared by every Minecraft version. */
    public boolean isInsideBuildHeight(int y) {
        return boundlessy$cubes != null && boundlessy$cubes.isEnabled()
            ? y > -WidePos.LIMIT && y < WidePos.LIMIT
            : y >= Game.minY(this) && y < Game.minY(this) + getHeight();
    }

    @Override
    public boolean isOutsideBuildHeight(int y) {
        return !isInsideBuildHeight(y);
    }

    /** Same as the game's own check, without refusing what is above or below the normal range. */
    public boolean hasChunksAt(int x0, int y0, int z0, int x1, int y1, int z1) {
        return (boundlessy$cubes.isEnabled() || y1 >= Game.minY(this) && y0 < Game.minY(this) + getHeight()) && ((Level) (Object) this).hasChunksAt(x0, z0, x1, z1);
    }

    @ModifyConstant(method = "isInWorldBoundsHorizontal", constant = {@Constant(intValue = 30000000), @Constant(intValue = -30000000)})
    private static int boundlessy$horizontalLimit(int limit) {
        return Integer.signum(limit) * WidePos.LIMIT;
    }

    @ModifyConstant(method = "isOutsideSpawnableHeight", constant = {@Constant(intValue = 20000000), @Constant(intValue = -20000000)})
    private static int boundlessy$spawnableLimit(int limit) {
        return Integer.signum(limit) * WidePos.LIMIT;
    }
}
