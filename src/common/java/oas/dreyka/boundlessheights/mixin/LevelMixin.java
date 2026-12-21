package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import oas.dreyka.boundlessheights.BoundlessHeights;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.cube.CubicLevel;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import oas.dreyka.boundlessheights.planet.place.PlaceRain;
import oas.dreyka.boundlessheights.server.ServerCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives each world its cubes and lets blocks exist far outside the normal height range. */
@Mixin(Level.class)
public abstract class LevelMixin implements CubicLevel, LevelReader {
    @Unique
    private LevelCubes boundlessheights$cubes;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void boundlessheights$createCubes(CallbackInfo info) {
        boundlessheights$cubes = BoundlessHeights.createCubes((Level) (Object) this);
    }

    @Override
    public LevelCubes boundlessheights$cubes() {
        return boundlessheights$cubes;
    }

    /** Not declared by every Minecraft version. */
    public boolean isInsideBuildHeight(int y) {
        return boundlessheights$cubes != null && boundlessheights$cubes.isEnabled()
            ? y > -WidePos.LIMIT && y < WidePos.LIMIT
            : y >= Game.minY(this) && y < Game.minY(this) + getHeight();
    }

    @Override
    public boolean isOutsideBuildHeight(int y) {
        return !isInsideBuildHeight(y);
    }

    /** Same as the game's own check, without refusing what is above or below the normal range. */
    @Override
    public boolean hasChunksAt(int x0, int y0, int z0, int x1, int y1, int z1) {
        return (boundlessheights$cubes.isEnabled() || y1 >= Game.minY(this) && y0 < Game.minY(this) + getHeight()) && ((Level) (Object) this).hasChunksAt(x0, z0, x1, z1);
    }

    @ModifyConstant(method = {"isInWorldBoundsHorizontal", "getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"}, constant = {@Constant(intValue = 30000000), @Constant(intValue = -30000000)})
    private static int boundlessheights$horizontalLimit(int limit) {
        return Integer.signum(limit) * WidePos.LIMIT;
    }

    @ModifyConstant(method = "isOutsideSpawnableHeight", constant = {@Constant(intValue = 20000000), @Constant(intValue = -20000000)})
    private static int boundlessheights$spawnableLimit(int limit) {
        return Integer.signum(limit) * WidePos.LIMIT;
    }

    /** The weather of the planet where the block is. */
    @ModifyExpressionValue(method = Game.RAIN_CHECK, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isRaining()Z"))
    private boolean boundlessheights$rainOfPlace(boolean raining, BlockPos pos) {
        return PlaceRain.falls((Level) (Object) this, pos, raining);
    }

    /** Chests, furnaces and pistons rest where nobody is close enough in height. */
    @ModifyReturnValue(method = "shouldTickBlocksAt(Lnet/minecraft/core/BlockPos;)Z", at = @At("RETURN"))
    private boolean boundlessheights$restWhenFar(boolean ticks, BlockPos pos) {
        return ticks && !(boundlessheights$cubes instanceof ServerCubes cubes && cubes.life().isPaused(pos));
    }

    /** Same as the game's own, without its edge at 30 million blocks. */
    @Override
    public int getMaxLocalRawBrightness(BlockPos pos, int skyDarkening) {
        return ((Level) (Object) this).getRawBrightness(pos, skyDarkening);
    }
}
