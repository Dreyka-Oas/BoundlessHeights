package oas.dreyka.boundlessheights.compat;

import com.mojang.serialization.Codec;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.Executor;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.shapes.VoxelShape;
import oas.dreyka.boundlessheights.BoundlessHeights;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;

/** What Minecraft 1.21.8 calls differently from the others. */
public final class Game {
    /** Class and method that move whoever eats a chorus fruit. */
    public static final String CHORUS_JUMP = "net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect";
    public static final String CHORUS_JUMP_METHOD = "apply";
    private static final Codec<PalettedContainer<BlockState>> BLOCK_STATES = PalettedContainer.codecRW(
        Block.BLOCK_STATE_REGISTRY, BlockState.CODEC, PalettedContainer.Strategy.SECTION_STATES, Blocks.AIR.defaultBlockState());

    /** Method of the world that tells whether rain falls on a block. */
    public static final String RAIN_CHECK = "precipitationAt";

    private Game() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(BoundlessHeights.MOD_ID, path);
    }

    public static Executor workers() {
        return Util.backgroundExecutor();
    }

    public static int minY(LevelHeightAccessor world) {
        return world.getMinY();
    }

    public static LevelChunkSection emptySection(Level level) {
        return new LevelChunkSection(level.registryAccess().lookupOrThrow(Registries.BIOME));
    }

    public static Codec<PalettedContainer<BlockState>> blockStates(Level level) {
        return BLOCK_STATES;
    }

    public static int lightDampening(BlockState state) {
        return state.getLightBlock();
    }

    public static VoxelShape occlusionShape(BlockState state, Direction side) {
        return LightEngine.getOcclusionShape(state, side);
    }

    /** Null when the type of the block entity is not known any more. */
    public static BlockEntity loadEntity(BlockPos pos, BlockState state, CompoundTag tag, Level level) {
        return BlockEntity.loadStatic(pos, state, tag, level.registryAccess());
    }

    public static CompoundTag savedData(LevelChunk chunk, BlockPos pos) {
        return chunk.getBlockEntityNbtForSaving(pos, chunk.getLevel().registryAccess());
    }

    /** What players see of a block entity. */
    public static CompoundTag shownData(BlockEntity entity) {
        return entity.getUpdateTag(entity.getLevel().registryAccess());
    }

    public static void receiveData(BlockEntity entity, CompoundTag data, Level level) {
        try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(entity.problemPath(), BoundlessHeights.LOGGER)) {
            entity.loadWithComponents(TagValueInput.create(problems, level.registryAccess(), data));
        }
    }

    public static RegionFile openRegion(Level level, String worldName, Path file, Path folder) throws IOException {
        return new RegionFile(new RegionStorageInfo(worldName, level.dimension(), "cubes"), file, folder, false);
    }

    /** Runs the action, on the light thread, once the light work already asked around the chunk is done. */
    public static void afterLight(ServerLevel level, int x, int z, Runnable action) {
        ((ThreadedLevelLightEngine) level.getLightEngine()).waitForPendingTasks(x, z).thenRun(action);
    }

    /** Has this player been sent the chunk? */
    public static boolean hasChunk(ServerPlayer player, int x, int z) {
        return player.getChunkTrackingView().contains(x, z) && !player.connection.chunkSender.isPending(ChunkPlace.key(x, z));
    }

    public static int viewDistance(ServerPlayer player) {
        return player.requestedViewDistance();
    }

    /** Is this chunk kept loaded by a command? */
    public static boolean isForced(ServerLevel level, long chunk) {
        return level.getForceLoadedChunks().contains(chunk);
    }
}
