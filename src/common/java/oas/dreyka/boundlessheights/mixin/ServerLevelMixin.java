package oas.dreyka.boundlessheights.mixin;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import oas.dreyka.boundlessheights.cube.CubicLevel;
import oas.dreyka.boundlessheights.server.ServerCubes;
import oas.dreyka.boundlessheights.storage.DimensionFolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs the cubes of a world along with the world itself: opening, ticking, saving, closing. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    /** Ticks before a block too far in height looks again whether someone came closer. */
    @Unique
    private static final int PAUSE = 20;

    @Unique
    private ServerCubes boundlessheights$server() {
        return (ServerCubes) CubicLevel.of((ServerLevel) (Object) this);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void boundlessheights$open(CallbackInfo info) {
        ServerLevel level = (ServerLevel) (Object) this;
        MinecraftServer server = level.getServer();
        boundlessheights$server().open(DimensionFolder.of(server, level.dimension()), server.getWorldData().getLevelName());
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void boundlessheights$tick(BooleanSupplier haveTime, CallbackInfo info) {
        boundlessheights$server().tick();
    }

    @Inject(method = "tickChunk", at = @At("TAIL"))
    private void boundlessheights$randomTicks(LevelChunk chunk, int speed, CallbackInfo info) {
        boundlessheights$server().life().randomTicks(chunk, speed);
    }

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$waitForPlayers(Entity entity, CallbackInfo info) {
        if (!boundlessheights$server().life().mayTick(entity)) {
            info.cancel();
        }
    }

    @Inject(method = "tickBlock", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$holdBlock(BlockPos pos, Block block, CallbackInfo info) {
        if (boundlessheights$server().life().isPaused(pos)) {
            ((ServerLevel) (Object) this).scheduleTick(pos, block, PAUSE);
            info.cancel();
        }
    }

    @Inject(method = "tickFluid", at = @At("HEAD"), cancellable = true)
    private void boundlessheights$holdFluid(BlockPos pos, Fluid fluid, CallbackInfo info) {
        if (boundlessheights$server().life().isPaused(pos)) {
            ((ServerLevel) (Object) this).scheduleTick(pos, fluid, PAUSE);
            info.cancel();
        }
    }

    @Inject(method = "save", at = @At("HEAD"))
    private void boundlessheights$save(ProgressListener progress, boolean flush, boolean skip, CallbackInfo info) {
        if (!skip) {
            boundlessheights$server().saveAll(flush);
        }
    }

    @Inject(method = "unload", at = @At("HEAD"))
    private void boundlessheights$unload(LevelChunk chunk, CallbackInfo info) {
        boundlessheights$server().unloadColumn(chunk);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void boundlessheights$close(CallbackInfo info) {
        boundlessheights$server().saveAll(true);
        boundlessheights$server().close();
    }
}
