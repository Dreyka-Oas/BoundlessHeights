package oas.dreyka.boundlesscosmos.mixin;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import oas.dreyka.boundlesscosmos.cube.CubicLevel;
import oas.dreyka.boundlesscosmos.server.ServerCubes;
import oas.dreyka.boundlesscosmos.storage.DimensionFolder;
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
    private ServerCubes boundlesscosmos$server() {
        return (ServerCubes) CubicLevel.of((ServerLevel) (Object) this);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void boundlesscosmos$open(CallbackInfo info) {
        ServerLevel level = (ServerLevel) (Object) this;
        MinecraftServer server = level.getServer();
        boundlesscosmos$server().open(DimensionFolder.of(server, level.dimension()), server.getWorldData().getLevelName());
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void boundlesscosmos$tick(BooleanSupplier haveTime, CallbackInfo info) {
        boundlesscosmos$server().tick();
    }

    @Inject(method = "tickChunk", at = @At("TAIL"))
    private void boundlesscosmos$randomTicks(LevelChunk chunk, int speed, CallbackInfo info) {
        boundlesscosmos$server().life().randomTicks(chunk, speed);
    }

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$waitForPlayers(Entity entity, CallbackInfo info) {
        if (!boundlesscosmos$server().life().mayTick(entity)) {
            info.cancel();
        }
    }

    @Inject(method = "tickBlock", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$holdBlock(BlockPos pos, Block block, CallbackInfo info) {
        if (boundlesscosmos$server().life().isPaused(pos)) {
            ((ServerLevel) (Object) this).scheduleTick(pos, block, PAUSE);
            info.cancel();
        }
    }

    @Inject(method = "tickFluid", at = @At("HEAD"), cancellable = true)
    private void boundlesscosmos$holdFluid(BlockPos pos, Fluid fluid, CallbackInfo info) {
        if (boundlesscosmos$server().life().isPaused(pos)) {
            ((ServerLevel) (Object) this).scheduleTick(pos, fluid, PAUSE);
            info.cancel();
        }
    }

    @Inject(method = "save", at = @At("HEAD"))
    private void boundlesscosmos$save(ProgressListener progress, boolean flush, boolean skip, CallbackInfo info) {
        if (!skip) {
            boundlesscosmos$server().saveAll(flush);
        }
    }

    @Inject(method = "unload", at = @At("HEAD"))
    private void boundlesscosmos$unload(LevelChunk chunk, CallbackInfo info) {
        boundlesscosmos$server().unloadColumn(chunk);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void boundlesscosmos$close(CallbackInfo info) {
        boundlesscosmos$server().saveAll(true);
        boundlesscosmos$server().close();
    }
}
