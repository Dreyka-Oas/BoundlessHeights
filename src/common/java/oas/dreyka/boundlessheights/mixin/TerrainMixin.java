package oas.dreyka.boundlessheights.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.cube.CubicLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** New ground has no bedrock floor where the rock goes on below. Only chunks just generated go through here. */
@Mixin(LevelChunk.class)
public abstract class TerrainMixin {
    /** The game scatters its bedrock over the five lowest layers. */
    private static final int BOUNDLESS_HEIGHTS$BEDROCK_LAYERS = 5;

    @Inject(method = "<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ProtoChunk;Lnet/minecraft/world/level/chunk/LevelChunk$PostLoadProcessor;)V", at = @At("TAIL"))
    private void boundlessheights$openFloor(ServerLevel level, ProtoChunk generated, LevelChunk.PostLoadProcessor postLoad, CallbackInfo info) {
        BlockState rock = CubicLevel.of(level).ground().home().rock();
        LevelChunkSection lowest = ((LevelChunk) (Object) this).getSections()[0];
        if (rock == null || !Settings.openBedrock() || !lowest.maybeHas(state -> state.is(Blocks.BEDROCK))) {
            return;
        }
        for (int i = 0; i < BOUNDLESS_HEIGHTS$BEDROCK_LAYERS << 8; i++) {
            if (lowest.getBlockState(i & 15, i >> 8, i >> 4 & 15).is(Blocks.BEDROCK)) {
                lowest.setBlockState(i & 15, i >> 8, i >> 4 & 15, rock, false);
            }
        }
    }
}
