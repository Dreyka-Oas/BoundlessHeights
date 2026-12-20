package oas.dreyka.boundlessheights.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.ticks.TickPriority;
import oas.dreyka.boundlessheights.BoundlessHeights;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeContents;

/** A cube read from disk, with the block entities and planned ticks to put back in the world with it. */
public record CubeData(Cube cube, List<CompoundTag> blockEntities, List<SavedTick<Block>> blockTicks, List<SavedTick<Fluid>> fluidTicks) {
    private static final Codec<List<SavedTick<Block>>> BLOCK_TICKS = ticksOf(BuiltInRegistries.BLOCK);
    private static final Codec<List<SavedTick<Fluid>>> FLUID_TICKS = ticksOf(BuiltInRegistries.FLUID);
    private static final Codec<BlockPos> PLACE = RecordCodecBuilder.create(fields -> fields.group(
        Codec.INT.fieldOf("x").forGetter(BlockPos::getX),
        Codec.INT.fieldOf("y").forGetter(BlockPos::getY),
        Codec.INT.fieldOf("z").forGetter(BlockPos::getZ)).apply(fields, BlockPos::new));

    private static <T> Codec<List<SavedTick<T>>> ticksOf(Registry<T> registry) {
        Codec<SavedTick<T>> tick = RecordCodecBuilder.create(fields -> fields.group(
            registry.byNameCodec().fieldOf("id").forGetter(SavedTick::type),
            BlockPos.CODEC.fieldOf("pos").forGetter(SavedTick::pos),
            Codec.INT.fieldOf("delay").forGetter(SavedTick::delay),
            Codec.INT.xmap(TickPriority::byValue, TickPriority::getValue).fieldOf("priority").forGetter(SavedTick::priority))
            .apply(fields, SavedTick::new));
        return tick.listOf();
    }

    private static <T> T decode(Codec<T> codec, Tag tag, T otherwise) {
        return tag == null ? otherwise : codec.parse(NbtOps.INSTANCE, tag).resultOrPartial(BoundlessHeights.LOGGER::error).orElse(otherwise);
    }

    private static <T> void store(CompoundTag tag, String name, Codec<T> codec, T value) {
        codec.encodeStart(NbtOps.INSTANCE, value).resultOrPartial(BoundlessHeights.LOGGER::error).ifPresent(encoded -> tag.put(name, encoded));
    }

    public static CubeData of(Cube cube) {
        return new CubeData(cube, List.of(), List.of(), List.of());
    }

    /** Safe on any thread. Null when the blocks cannot be read. */
    public static CubeData read(ServerLevel level, int sectionY, CompoundTag tag) {
        PalettedContainer<BlockState> states = decode(Game.blockStates(level), tag.get("block_states"), null);
        if (states == null) {
            BoundlessHeights.LOGGER.error("Damaged cube at height {}", sectionY);
            return null;
        }
        LevelChunkSection section = new LevelChunkSection(states, Game.emptySection(level).getBiomes());
        List<CompoundTag> blockEntities = new ArrayList<>();
        if (tag.get("block_entities") instanceof ListTag list) {
            for (Tag entry : list) {
                if (entry instanceof CompoundTag entity) {
                    blockEntities.add(entity);
                }
            }
        }
        return new CubeData(
            new Cube(sectionY, section),
            blockEntities,
            decode(BLOCK_TICKS, tag.get("block_ticks"), List.of()),
            decode(FLUID_TICKS, tag.get("fluid_ticks"), List.of()));
    }

    /** Copies a loaded cube into a tag. World thread only. */
    public static CompoundTag write(ServerLevel level, LevelChunk chunk, Cube cube) {
        CompoundTag tag = NbtUtils.addCurrentDataVersion(new CompoundTag());
        store(tag, "block_states", Game.blockStates(level), cube.section().getStates());
        ListTag blockEntities = new ListTag();
        for (BlockPos pos : CubeContents.blockEntitiesIn(chunk, cube.y())) {
            CompoundTag saved = Game.savedData(chunk, pos);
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
            store(tag, "block_ticks", BLOCK_TICKS, blocks);
        }
        if (!fluids.isEmpty()) {
            store(tag, "fluid_ticks", FLUID_TICKS, fluids);
        }
        return tag;
    }

    private static <T> List<SavedTick<T>> ticksIn(LevelChunkTicks<T> ticks, int sectionY, long now) {
        return ticks.getAll()
            .filter(tick -> SectionPos.blockToSectionCoord(tick.pos().getY()) == sectionY)
            .map(tick -> new SavedTick<>(tick.type(), tick.pos(), (int) (tick.triggerTick() - now), tick.priority()))
            .toList();
    }

    /** Puts the block entities and ticks back, once the cube itself is in its chunk. */
    public void restoreInto(ServerLevel level, LevelChunk chunk) {
        for (CompoundTag tag : blockEntities) {
            BlockPos pos = decode(PLACE, tag, null);
            BlockEntity entity = pos == null ? null : Game.loadEntity(pos, chunk.getBlockState(pos), tag, level);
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
