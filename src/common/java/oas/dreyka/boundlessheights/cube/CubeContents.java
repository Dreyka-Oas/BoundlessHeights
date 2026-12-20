package oas.dreyka.boundlessheights.cube;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.LevelChunkTicks;

/** What belongs to a cube but is kept in its chunk: block entities and planned ticks. */
public final class CubeContents {
    private CubeContents() {
    }

    public static List<BlockPos> blockEntitiesIn(LevelChunk chunk, int sectionY) {
        List<BlockPos> positions = new ArrayList<>();
        for (BlockPos pos : chunk.getBlockEntities().keySet()) {
            if (SectionPos.blockToSectionCoord(pos.getY()) == sectionY) {
                positions.add(pos);
            }
        }
        return positions;
    }

    /** Removes from the chunk all that belongs to a cube about to leave memory. */
    public static void removeFrom(LevelChunk chunk, int sectionY) {
        for (BlockPos pos : blockEntitiesIn(chunk, sectionY)) {
            chunk.removeBlockEntity(pos);
        }
        ((LevelChunkTicks<Block>) chunk.getBlockTicks()).removeIf(tick -> SectionPos.blockToSectionCoord(tick.pos().getY()) == sectionY);
        ((LevelChunkTicks<Fluid>) chunk.getFluidTicks()).removeIf(tick -> SectionPos.blockToSectionCoord(tick.pos().getY()) == sectionY);
    }
}
