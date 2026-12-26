package oas.dreyka.boundlesscosmos.server.view;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortIterator;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlesscosmos.cube.Cube;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import oas.dreyka.boundlesscosmos.net.message.ColumnMessage;
import oas.dreyka.boundlesscosmos.net.message.CubeMessage;
import oas.dreyka.boundlesscosmos.net.LayerBytes;
import oas.dreyka.boundlesscosmos.net.Network;

/** Sends cubes to the players, then what changes in them, gathered over a tick. */
public final class CubeSender {
    private final ServerLevel level;
    private final Viewers viewers;
    private final Set<CubeColumn> changedHeights = new ObjectOpenHashSet<>();
    private final Long2ObjectOpenHashMap<ShortOpenHashSet> changedBlocks = new Long2ObjectOpenHashMap<>();
    private final LightSender light;

    public CubeSender(ServerLevel level, Viewers viewers) {
        this.level = level;
        this.viewers = viewers;
        this.light = new LightSender(level, viewers);
    }

    public LightSender light() {
        return light;
    }

    public void heightsChanged(CubeColumn column) {
        changedHeights.add(column);
    }

    public void blockChanged(BlockPos pos) {
        changedBlocks.computeIfAbsent(SectionPos.asLong(pos), key -> new ShortOpenHashSet()).add(SectionPos.sectionRelativePos(pos));
    }

    public void forget(CubeColumn column) {
        changedHeights.remove(column);
    }

    void sendHeights(ServerPlayer player, CubeColumn column) {
        if (column.sky() != null) {
            Network.send(player, OutgoingMessages.heightsOf(column));
        }
    }

    /** Sends a cube with its light, or only the light when there are no blocks. Returns false when there was neither. */
    boolean sendSection(ServerPlayer player, CubeColumn column, int sectionY, Cube cube) {
        SectionPos pos = SectionPos.of(column.chunk().getPos(), sectionY);
        LightSender.Light shown = light.show(pos);
        if (cube != null) {
            List<BlockEntity> tooMuch = new ArrayList<>();
            Network.send(player, new CubeMessage(pos.x(), sectionY, pos.z(), CubeMessage.bytesOf(cube.section()),
                LayerBytes.copy(shown.sky()), LayerBytes.copy(shown.block()), OutgoingMessages.entitiesOf(column.chunk(), sectionY, tooMuch)));
            // Once the cube is there, the game's own packet fills each of them.
            tooMuch.forEach(entity -> player.connection.send(ClientboundBlockEntityDataPacket.create(entity)));
            return true;
        }
        if (!shown.isMissing()) {
            Network.send(player, shown.message(pos));
            return true;
        }
        return false;
    }

    public void sendChanges() {
        for (CubeColumn column : changedHeights) {
            List<ServerPlayer> players = column.sky() == null ? List.of() : viewers.knowingColumn(column.chunk().getPos());
            if (!players.isEmpty()) {
                ColumnMessage heights = OutgoingMessages.heightsOf(column);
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
        light.sendChanges();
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

    private static void send(List<ServerPlayer> players, Packet<?> packet) {
        players.forEach(player -> player.connection.send(packet));
    }
}
