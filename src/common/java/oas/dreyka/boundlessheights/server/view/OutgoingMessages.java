package oas.dreyka.boundlessheights.server.view;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.CubeContents;
import oas.dreyka.boundlessheights.cube.scan.WideHeightmap;
import oas.dreyka.boundlessheights.net.message.ColumnMessage;
import oas.dreyka.boundlessheights.net.message.CubeMessage;

/** Builds what the server tells players about a column or a cube, copied so later changes do not leak in. */
final class OutgoingMessages {
    private OutgoingMessages() {
    }

    static ColumnMessage heightsOf(CubeColumn column) {
        Map<Heightmap.Types, int[]> heights = new EnumMap<>(Heightmap.Types.class);
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            int[] wide = ((WideHeightmap) entry.getValue()).boundlessheights$wide();
            if (wide != null && entry.getKey().sendToClient()) {
                heights.put(entry.getKey(), wide.clone());
            }
        }
        ChunkPos pos = column.chunk().getPos();
        return new ColumnMessage(ChunkPlace.x(pos), ChunkPlace.z(pos), column.sky().clone(), heights);
    }

    static List<CubeMessage.Entity> entitiesOf(LevelChunk chunk, int sectionY) {
        List<CubeMessage.Entity> entities = new ArrayList<>();
        for (BlockPos pos : CubeContents.blockEntitiesIn(chunk, sectionY)) {
            BlockEntity entity = chunk.getBlockEntities().get(pos);
            int place = (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4 | pos.getX() & 15;
            entities.add(new CubeMessage.Entity(place, entity.getType(), Game.shownData(entity)));
        }
        return entities;
    }
}
