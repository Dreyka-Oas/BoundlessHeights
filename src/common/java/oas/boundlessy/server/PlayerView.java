package oas.boundlessy.server;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.boundlessy.config.Settings;
import oas.boundlessy.cube.Cube;
import oas.boundlessy.cube.CubeColumn;
import oas.boundlessy.cube.WidePos;
import oas.boundlessy.net.ForgetPayload;
import oas.boundlessy.net.Network;

/**
 * What one player has been sent, and the walk through the cubes around them, nearest first, a few per tick: the same
 * thing the game does for chunks, with height as a third direction.
 */
final class PlayerView {
    /** Cubes are dropped this many sections after they stop being wanted, so a small step back costs nothing. */
    static final int MARGIN = 2;
    private static final int STEPS_PER_TICK = 4000;

    private final ServerCubes cubes;
    private final ServerPlayer player;
    private final Long2ObjectOpenHashMap<IntOpenHashSet> known = new Long2ObjectOpenHashMap<>();
    private long center = Long.MIN_VALUE;
    private ViewOrder order;
    private int cursor;

    PlayerView(ServerCubes cubes, ServerPlayer player) {
        this.cubes = cubes;
        this.player = player;
    }

    ServerPlayer player() {
        return player;
    }

    boolean knows(int x, int y, int z) {
        IntOpenHashSet heights = known.get(ChunkPos.pack(x, z));
        return heights != null && heights.contains(y);
    }

    boolean knowsColumn(int x, int z) {
        return known.containsKey(ChunkPos.pack(x, z));
    }

    /** The chunk is about to be sent again from scratch, or was dropped. */
    void forgetColumn(long chunk) {
        known.remove(chunk);
    }

    /** Is this section close enough to this player to stay loaded? */
    boolean keeps(int x, int y, int z) {
        SectionPos at = SectionPos.of(player);
        return order != null
            && Math.abs(y - at.y()) <= order.vertical + MARGIN
            && Math.abs(x - at.x()) <= order.horizontal + MARGIN
            && Math.abs(z - at.z()) <= order.horizontal + MARGIN;
    }

    void update() {
        SectionPos at = SectionPos.of(player);
        int distance = Math.clamp(player.requestedViewDistance(), 2, cubes.server().getPlayerList().getViewDistance());
        ViewOrder wanted = ViewOrder.of(distance, Settings.verticalDistance());
        if (center != at.asLong() || order != wanted) {
            center = at.asLong();
            order = wanted;
            cursor = 0;
        }
        ChunkMap chunks = cubes.serverLevel().getChunkSource().chunkMap;
        int sends = Settings.cubesPerTick();
        for (int steps = Math.min(STEPS_PER_TICK, order.size()); steps > 0 && sends > 0; steps--) {
            if (cursor >= order.size()) {
                cursor = 0;
            }
            int index = cursor++;
            int y = at.y() + order.y(index);
            if (!cubes.isOutside(y) || Math.abs(y) >= WidePos.SECTION_LIMIT) {
                continue;
            }
            int x = at.x() + order.x(index);
            int z = at.z() + order.z(index);
            if (!knows(x, y, z) && chunks.isChunkTracked(player, x, z) && show(x, y, z)) {
                sends--;
            }
        }
    }

    /** Returns true when something was sent. */
    private boolean show(int x, int y, int z) {
        LevelChunk chunk = cubes.serverLevel().getChunkSource().getChunkNow(x, z);
        if (chunk == null) {
            return false;
        }
        CubeColumn column = CubeColumn.of(chunk);
        Cube cube = column.peek(y);
        if (cube == null && cubes.request(column, y) || cube != null && !cube.isLit()) {
            return false;
        }
        boolean first = !knowsColumn(x, z);
        known.computeIfAbsent(ChunkPos.pack(x, z), key -> new IntOpenHashSet()).add(y);
        if (first) {
            cubes.sendHeights(player, column);
        }
        return cubes.sendSection(player, column, y, cube);
    }

    /** Tells the client to drop what is now too high or too low, and forgets the chunks it no longer has. */
    void prune() {
        if (order == null) {
            return;
        }
        ChunkMap chunks = cubes.serverLevel().getChunkSource().chunkMap;
        int playerY = SectionPos.blockToSectionCoord(player.getBlockY());
        var columns = known.long2ObjectEntrySet().fastIterator();
        while (columns.hasNext()) {
            Long2ObjectMap.Entry<IntOpenHashSet> entry = columns.next();
            int x = ChunkPos.getX(entry.getLongKey());
            int z = ChunkPos.getZ(entry.getLongKey());
            if (!chunks.isChunkTracked(player, x, z)) {
                columns.remove();
                continue;
            }
            IntArrayList tooFar = new IntArrayList();
            IntIterator heights = entry.getValue().iterator();
            while (heights.hasNext()) {
                int y = heights.nextInt();
                if (Math.abs(y - playerY) > order.vertical + MARGIN) {
                    heights.remove();
                    tooFar.add(y);
                }
            }
            if (!tooFar.isEmpty()) {
                Network.send(player, new ForgetPayload(x, z, tooFar.toIntArray()));
            }
            if (entry.getValue().isEmpty()) {
                columns.remove();
            }
        }
    }
}
