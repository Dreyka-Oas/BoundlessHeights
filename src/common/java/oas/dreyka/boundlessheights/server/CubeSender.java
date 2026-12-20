package oas.dreyka.boundlessheights.server;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortIterator;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.cube.ChunkPlace;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.CubeContents;
import oas.dreyka.boundlessheights.cube.WideHeightmap;
import oas.dreyka.boundlessheights.net.ColumnMessage;
import oas.dreyka.boundlessheights.net.CubeMessage;
import oas.dreyka.boundlessheights.net.LayerBytes;
import oas.dreyka.boundlessheights.net.LightMessage;
import oas.dreyka.boundlessheights.net.Network;

/** Sends cubes to the players, then what changes in them, gathered over a tick. */
final class CubeSender {
    private final ServerLevel level;
    private final Viewers viewers;
    private final Set<CubeColumn> changedHeights = new ObjectOpenHashSet<>();
    private final Long2ObjectOpenHashMap<ShortOpenHashSet> changedBlocks = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet changedLight = new LongOpenHashSet();
    /** Light last shown to the players, sky then block: the same object means nothing new to send. */
    private final Long2ObjectOpenHashMap<DataLayer[]> shownLight = new Long2ObjectOpenHashMap<>();

    CubeSender(ServerLevel level, Viewers viewers) {
        this.level = level;
        this.viewers = viewers;
    }

    void heightsChanged(CubeColumn column) {
        changedHeights.add(column);
    }

    void blockChanged(BlockPos pos) {
        changedBlocks.computeIfAbsent(SectionPos.asLong(pos), key -> new ShortOpenHashSet()).add(SectionPos.sectionRelativePos(pos));
    }

    void lightChanged(SectionPos pos) {
        changedLight.add(pos.asLong());
    }

    void forget(SectionPos pos) {
        shownLight.remove(pos.asLong());
    }

    void forget(CubeColumn column) {
        changedHeights.remove(column);
    }

    /** Drops the light nobody is shown any more. */
    void prune() {
        shownLight.keySet().removeIf((long key) -> !viewers.isKnown(key));
    }

    void sendHeights(ServerPlayer player, CubeColumn column) {
        if (column.sky() != null) {
            Network.send(player, heightsOf(column));
        }
    }

    private static ColumnMessage heightsOf(CubeColumn column) {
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

    /** Sends a cube with its light, or only the light when there are no blocks. Returns false when there was neither. */
    boolean sendSection(ServerPlayer player, CubeColumn column, int sectionY, Cube cube) {
        ChunkPos chunk = column.chunk().getPos();
        SectionPos pos = SectionPos.of(chunk, sectionY);
        DataLayer sky = layer(LightLayer.SKY, pos);
        DataLayer light = layer(LightLayer.BLOCK, pos);
        if (sky != null || light != null) {
            shownLight.putIfAbsent(pos.asLong(), new DataLayer[] {sky, light});
        }
        if (cube != null) {
            Network.send(player, new CubeMessage(ChunkPlace.x(chunk), sectionY, ChunkPlace.z(chunk), CubeMessage.bytesOf(cube.section()),
                LayerBytes.copy(sky), LayerBytes.copy(light), entitiesOf(column.chunk(), sectionY)));
            return true;
        }
        if (sky != null || light != null) {
            Network.send(player, new LightMessage(ChunkPlace.x(chunk), sectionY, ChunkPlace.z(chunk), LayerBytes.copy(sky), LayerBytes.copy(light)));
            return true;
        }
        return false;
    }

    private DataLayer layer(LightLayer type, SectionPos pos) {
        return level.getLightEngine().getLayerListener(type).getDataLayerData(pos);
    }

    private List<CubeMessage.Entity> entitiesOf(LevelChunk chunk, int sectionY) {
        List<CubeMessage.Entity> entities = new ArrayList<>();
        for (BlockPos pos : CubeContents.blockEntitiesIn(chunk, sectionY)) {
            BlockEntity entity = chunk.getBlockEntities().get(pos);
            int place = (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4 | pos.getX() & 15;
            entities.add(new CubeMessage.Entity(place, entity.getType(), Game.shownData(entity)));
        }
        return entities;
    }

    void sendChanges() {
        for (CubeColumn column : changedHeights) {
            List<ServerPlayer> players = column.sky() == null ? List.of() : viewers.knowingColumn(column.chunk().getPos());
            if (!players.isEmpty()) {
                ColumnMessage heights = heightsOf(column);
                players.forEach(player -> Network.send(player, heights));
            }
        }
        changedHeights.clear();
        for (Long2ObjectMap.Entry<ShortOpenHashSet> entry : changedBlocks.long2ObjectEntrySet()) {
            List<ServerPlayer> players = viewers.knowing(entry.getLongKey());
            if (!players.isEmpty()) {
                sendBlocks(players, SectionPos.of(entry.getLongKey()), entry.getValue());
            }
        }
        changedBlocks.clear();
        sendLight();
    }

    private void sendBlocks(List<ServerPlayer> players, SectionPos section, ShortOpenHashSet changes) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(section.x(), section.z());
        Cube cube = chunk == null ? null : CubeColumn.of(chunk).peek(section.y());
        if (cube == null) {
            return;
        }
        if (changes.size() == 1) {
            BlockPos pos = section.relativeToBlockPos(changes.iterator().nextShort());
            send(players, new ClientboundBlockUpdatePacket(pos, chunk.getBlockState(pos)));
        } else {
            send(players, new ClientboundSectionBlocksUpdatePacket(section, changes, cube.section()));
        }
        ShortIterator iterator = changes.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = section.relativeToBlockPos(iterator.nextShort());
            BlockEntity entity = chunk.getBlockState(pos).hasBlockEntity() ? level.getBlockEntity(pos) : null;
            Packet<?> packet = entity == null ? null : entity.getUpdatePacket();
            if (packet != null) {
                send(players, packet);
            }
        }
    }

    private void sendLight() {
        var sections = changedLight.iterator();
        while (sections.hasNext()) {
            long key = sections.nextLong();
            SectionPos pos = SectionPos.of(key);
            DataLayer[] current = {layer(LightLayer.SKY, pos), layer(LightLayer.BLOCK, pos)};
            DataLayer[] shown = shownLight.get(key);
            if (current[0] == null && current[1] == null || shown != null && shown[0] == current[0] && shown[1] == current[1]) {
                continue;
            }
            List<ServerPlayer> players = viewers.knowing(key);
            if (!players.isEmpty()) {
                shownLight.put(key, current);
                LightMessage message = new LightMessage(pos.x(), pos.y(), pos.z(), LayerBytes.copy(current[0]), LayerBytes.copy(current[1]));
                players.forEach(player -> Network.send(player, message));
            }
        }
        changedLight.clear();
    }

    private static void send(List<ServerPlayer> players, Packet<?> packet) {
        players.forEach(player -> player.connection.send(packet));
    }
}
