package oas.boundlessy.mixin;

import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.boundlessy.cube.CubicLevel;
import oas.boundlessy.server.DimensionFolder;
import oas.boundlessy.server.ServerCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs the cubes of a world along with the world itself: opening, ticking, saving, closing. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Unique
    private ServerCubes boundlessy$server() {
        return (ServerCubes) CubicLevel.of((ServerLevel) (Object) this);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void boundlessy$open(CallbackInfo info) {
        ServerLevel level = (ServerLevel) (Object) this;
        MinecraftServer server = level.getServer();
        boundlessy$server().open(DimensionFolder.of(server, level.dimension()), server.getWorldData().getLevelName());
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void boundlessy$tick(BooleanSupplier haveTime, CallbackInfo info) {
        boundlessy$server().tick();
    }

    @Inject(method = "tickChunk", at = @At("TAIL"))
    private void boundlessy$randomTicks(LevelChunk chunk, int speed, CallbackInfo info) {
        boundlessy$server().randomTicks(chunk, speed);
    }

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void boundlessy$waitForPlayers(Entity entity, CallbackInfo info) {
        if (!boundlessy$server().mayTick(entity)) {
            info.cancel();
        }
    }

    @Inject(method = "save", at = @At("HEAD"))
    private void boundlessy$save(ProgressListener progress, boolean flush, boolean skip, CallbackInfo info) {
        if (!skip) {
            boundlessy$server().saveAll(flush);
        }
    }

    @Inject(method = "unload", at = @At("HEAD"))
    private void boundlessy$unload(LevelChunk chunk, CallbackInfo info) {
        boundlessy$server().unloadColumn(chunk);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void boundlessy$close(CallbackInfo info) {
        boundlessy$server().saveAll(true);
        boundlessy$server().close();
    }
}
