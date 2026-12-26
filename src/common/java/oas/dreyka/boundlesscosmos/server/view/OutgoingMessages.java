package oas.dreyka.boundlesscosmos.server.view;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlesscosmos.compat.Game;
import oas.dreyka.boundlesscosmos.cube.pos.ChunkPlace;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import oas.dreyka.boundlesscosmos.cube.CubeContents;
import oas.dreyka.boundlesscosmos.cube.scan.WideHeightmap;
import oas.dreyka.boundlesscosmos.net.message.ColumnMessage;
import oas.dreyka.boundlesscosmos.net.message.CubeMessage;

/** Builds what the server tells players about a column or a cube, copied so later changes do not leak in. */
final class OutgoingMessages {
    /** Size in memory, always more than on the wire: well under the 1 MB the game accepts, blocks and light included. */
    private static final int MAX_ENTITY_BYTES = 512 * 1024;

    private OutgoingMessages() {
    }

    static ColumnMessage heightsOf(CubeColumn column) {
        Map<Heightmap.Types, int[]> heights = new EnumMap<>(Heightmap.Types.class);
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            int[] wide = ((WideHeightmap) entry.getValue()).boundlesscosmos$wide();
            if (wide != null && entry.getKey().sendToClient()) {
                heights.put(entry.getKey(), wide.clone());
            }
        }
        ChunkPos pos = column.chunk().getPos();
        return new ColumnMessage(ChunkPlace.x(pos), ChunkPlace.z(pos), column.sky().clone(), heights);
    }

    /**
     * The block entities to put in the message of a cube. Those with too much data for one message are added to the
     * other list instead: a message over 1 MB throws the player out.
     */
    static List<CubeMessage.Entity> entitiesOf(LevelChunk chunk, int sectionY, List<BlockEntity> tooMuch) {
        List<CubeMessage.Entity> entities = new ArrayList<>();
        int bytes = 0;
        for (BlockPos pos : CubeContents.blockEntitiesIn(chunk, sectionY)) {
            BlockEntity entity = chunk.getBlockEntities().get(pos);
            CompoundTag data = Game.shownData(entity);
            int size = data == null ? 0 : data.sizeInBytes();
            if (bytes + size > MAX_ENTITY_BYTES) {
                tooMuch.add(entity);
                continue;
            }
            bytes += size;
            int place = (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4 | pos.getX() & 15;
            entities.add(new CubeMessage.Entity(place, entity.getType(), data));
        }
        return entities;
    }
}
