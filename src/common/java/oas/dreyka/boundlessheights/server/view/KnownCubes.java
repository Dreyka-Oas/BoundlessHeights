package oas.dreyka.boundlessheights.server.view;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.net.message.ForgetMessage;
import oas.dreyka.boundlessheights.net.Network;

/** The sections one player has been sent, per chunk. */
final class KnownCubes {
    private final Long2ObjectOpenHashMap<IntOpenHashSet> columns = new Long2ObjectOpenHashMap<>();

    boolean contains(int x, int y, int z) {
        IntOpenHashSet heights = columns.get(ChunkPlace.key(x, z));
        return heights != null && heights.contains(y);
    }

    boolean hasColumn(int x, int z) {
        return columns.containsKey(ChunkPlace.key(x, z));
    }

    void add(int x, int y, int z) {
        columns.computeIfAbsent(ChunkPlace.key(x, z), key -> new IntOpenHashSet()).add(y);
    }

    void forgetColumn(long chunk) {
        columns.remove(chunk);
    }

    /** Tells the client to drop what is further than this from the player in height, and forgets the chunks it no longer has. */
    void prune(ServerPlayer player, int playerY, int reach) {
        var entries = columns.long2ObjectEntrySet().fastIterator();
        while (entries.hasNext()) {
            Long2ObjectMap.Entry<IntOpenHashSet> entry = entries.next();
            int x = ChunkPos.getX(entry.getLongKey());
            int z = ChunkPos.getZ(entry.getLongKey());
            if (!Game.hasChunk(player, x, z)) {
                entries.remove();
                continue;
            }
            IntArrayList tooFar = takeFar(entry.getValue(), playerY, reach);
            if (!tooFar.isEmpty()) {
                Network.send(player, new ForgetMessage(x, z, tooFar.toIntArray()));
            }
            if (entry.getValue().isEmpty()) {
                entries.remove();
            }
        }
    }

    private static IntArrayList takeFar(IntOpenHashSet heights, int playerY, int reach) {
        IntArrayList tooFar = new IntArrayList();
        IntIterator iterator = heights.iterator();
        while (iterator.hasNext()) {
            int y = iterator.nextInt();
            if (Math.abs(y - playerY) > reach) {
                iterator.remove();
                tooFar.add(y);
            }
        }
        return tooFar;
    }
}
