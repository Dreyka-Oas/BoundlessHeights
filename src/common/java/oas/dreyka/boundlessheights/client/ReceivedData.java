package oas.dreyka.boundlessheights.client;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.scan.WideHeightmap;
import oas.dreyka.boundlessheights.net.message.ColumnMessage;
import oas.dreyka.boundlessheights.net.message.CubeMessage;

/** Puts the heights and block entities the server sent into the client's chunks. */
final class ReceivedData {
    private ReceivedData() {
    }

    static void copyHeights(CubeColumn column, ColumnMessage message) {
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            int[] heights = message.heights().get(entry.getKey());
            if (heights != null) {
                ((WideHeightmap) entry.getValue()).boundlessheights$setWide(heights.clone());
            }
        }
    }

    static void loadBlockEntities(Level level, LevelChunk chunk, CubeMessage message) {
        if (message.entities().isEmpty()) {
            return;
        }
        BlockPos origin = SectionPos.of(message.x(), message.y(), message.z()).origin();
        for (CubeMessage.Entity sent : message.entities()) {
            BlockPos pos = origin.offset(sent.place() & 15, sent.place() >> 8, sent.place() >> 4 & 15);
            BlockEntity entity = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
            if (entity != null && sent.data() != null && entity.getType() == sent.type()) {
                Game.receiveData(entity, sent.data(), level);
            }
        }
    }
}
