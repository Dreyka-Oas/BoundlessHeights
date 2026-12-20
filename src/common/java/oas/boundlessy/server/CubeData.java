package oas.boundlessy.server;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.SavedTick;
import oas.boundlessy.BoundlessY;
import oas.boundlessy.cube.Cube;
import oas.boundlessy.cube.CubeContents;

/** A cube read from disk, with the block entities and planned ticks to put back in the world with it. */
record CubeData(Cube cube, List<CompoundTag> blockEntities, List<SavedTick<Block>> blockTicks, List<SavedTick<Fluid>> fluidTicks) {
    private static final Codec<List<SavedTick<Block>>> BLOCK_TICKS = SavedTick.codec(BuiltInRegistries.BLOCK.byNameCodec()).listOf();
    private static final Codec<List<SavedTick<Fluid>>> FLUID_TICKS = SavedTick.codec(BuiltInRegistries.FLUID.byNameCodec()).listOf();

    static CubeData of(Cube cube) {
        return new CubeData(cube, List.of(), List.of(), List.of());
    }

    /** Safe on any thread. Null when the blocks cannot be read. */
    static CubeData read(ServerLevel level, int sectionY, CompoundTag tag) {
        var factory = level.palettedContainerFactory();
        PalettedContainer<BlockState> states = factory.blockStatesContainerCodec()
            .parse(NbtOps.INSTANCE, tag.getCompoundOrEmpty("block_states"))
            .resultOrPartial(error -> BoundlessY.LOGGER.error("Damaged cube at height {}: {}", sectionY, error))
            .orElse(null);
        if (states == null) {
            return null;
        }
        LevelChunkSection section = new LevelChunkSection(states, new LevelChunkSection(factory).getBiomes());
        return new CubeData(
            new Cube(sectionY, section),
            tag.getListOrEmpty("block_entities").compoundStream().toList(),
            tag.read("block_ticks", BLOCK_TICKS).orElse(List.of()),
            tag.read("fluid_ticks", FLUID_TICKS).orElse(List.of()));
    }

    /** Copies a loaded cube into a tag. World thread only. */
    static CompoundTag write(ServerLevel level, LevelChunk chunk, Cube cube) {
        CompoundTag tag = NbtUtils.addCurrentDataVersion(new CompoundTag());
        tag.store("block_states", level.palettedContainerFactory().blockStatesContainerCodec(), cube.section().getStates());
        ListTag blockEntities = new ListTag();
        for (BlockPos pos : CubeContents.blockEntitiesIn(chunk, cube.y())) {
            CompoundTag saved = chunk.getBlockEntityNbtForSaving(pos, level.registryAccess());
            if (saved != null) {
                blockEntities.add(saved);
            }
        }
        if (!blockEntities.isEmpty()) {
            tag.put("block_entities", blockEntities);
        }
        long now = level.getGameTime();
        List<SavedTick<Block>> blocks = ticksIn((LevelChunkTicks<Block>) chunk.getBlockTicks(), cube.y(), now);
        List<SavedTick<Fluid>> fluids = ticksIn((LevelChunkTicks<Fluid>) chunk.getFluidTicks(), cube.y(), now);
        if (!blocks.isEmpty()) {
            tag.store("block_ticks", BLOCK_TICKS, blocks);
        }
        if (!fluids.isEmpty()) {
            tag.store("fluid_ticks", FLUID_TICKS, fluids);
        }
        return tag;
    }

    private static <T> List<SavedTick<T>> ticksIn(LevelChunkTicks<T> ticks, int sectionY, long now) {
        return ticks.count() == 0 ? List.of()
            : ticks.pack(now).stream().filter(tick -> SectionPos.blockToSectionCoord(tick.pos().getY()) == sectionY).toList();
    }

    /** Puts the block entities and ticks back, once the cube itself is in its chunk. */
    void restoreInto(ServerLevel level, LevelChunk chunk) {
        for (CompoundTag tag : blockEntities) {
            BlockPos pos = BlockEntity.getPosFromTag(chunk.getPos(), tag);
            BlockEntity entity = BlockEntity.loadStatic(pos, chunk.getBlockState(pos), tag, level.registryAccess());
            if (entity != null) {
                chunk.addAndRegisterBlockEntity(entity);
            }
        }
        long now = level.getGameTime();
        for (SavedTick<Block> tick : blockTicks) {
            level.getBlockTicks().schedule(tick.unpack(now, level.nextSubTickCount()));
        }
        for (SavedTick<Fluid> tick : fluidTicks) {
            level.getFluidTicks().schedule(tick.unpack(now, level.nextSubTickCount()));
        }
    }
}
