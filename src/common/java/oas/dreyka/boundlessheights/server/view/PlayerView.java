package oas.dreyka.boundlessheights.server.view;

import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import oas.dreyka.boundlessheights.server.ServerCubes;

/**
 * What one player has been sent, and the walk through the cubes around them, nearest first, a few per tick: the same
 * thing the game does for chunks, with height as a third direction.
 */
public final class PlayerView {
    /** Cubes are dropped this many sections after they stop being wanted, so a small step back costs nothing. */
    public static final int MARGIN = 2;
    private static final int STEPS_PER_TICK = 4000;
    /** Once everything around has been shown, how long until the next look: a planet or a cube may have been missed. */
    private static final int REST_TICKS = 20;

    private final ServerCubes cubes;
    private final ServerPlayer player;
    private final KnownCubes known = new KnownCubes();
    private long center = Long.MIN_VALUE;
    private ViewOrder order;
    private int cursor;
    /** Cubes looked at since the last one that still had to be shown. */
    private int settled;
    private int rest;

    PlayerView(ServerCubes cubes, ServerPlayer player) {
        this.cubes = cubes;
        this.player = player;
    }

    ServerPlayer player() {
        return player;
    }

    boolean knows(int x, int y, int z) {
        return known.contains(x, y, z);
    }

    boolean knowsColumn(int x, int z) {
        return known.hasColumn(x, z);
    }

    /** The chunk is about to be sent again from scratch, or was dropped. */
    void forgetColumn(long chunk) {
        known.forgetColumn(chunk);
        rest = 0;
    }

    /** Is this section close enough to this player to stay loaded? */
    boolean keeps(int x, int y, int z) {
        SectionPos at = SectionPos.of(player);
        return order != null
            && Math.abs(y - at.y()) <= order.vertical + MARGIN
            && Math.abs(x - at.x()) <= order.horizontal + MARGIN
            && Math.abs(z - at.z()) <= order.horizontal + MARGIN;
    }

    /** Is this section close enough in height for things to live there, given that its chunk does? */
    boolean livesAt(int x, int y, int z, int height) {
        return keeps(x, y, z) && Math.abs(y - SectionPos.of(player).y()) <= height;
    }

    void update() {
        SectionPos at = SectionPos.of(player);
        int distance = Math.max(2, Math.min(Game.viewDistance(player), cubes.serverLevel().getServer().getPlayerList().getViewDistance()));
        ViewOrder wanted = ViewOrder.of(distance, Settings.viewHeight(distance));
        if (center != at.asLong() || order != wanted) {
            center = at.asLong();
            order = wanted;
            cursor = 0;
            settled = 0;
            rest = 0;
        }
        if (rest > 0) {
            rest--;
            return;
        }
        int sends = Settings.cubesPerTick();
        for (int steps = Math.min(STEPS_PER_TICK, order.size()); steps > 0 && sends > 0; steps--) {
            if (cursor >= order.size()) {
                cursor = 0;
            }
            int index = cursor++;
            if (++settled > order.size()) {
                settled = 0;
                rest = REST_TICKS;
                return;
            }
            int y = at.y() + order.y(index);
            if (!cubes.isOutside(y) || Math.abs(y) >= WidePos.SECTION_LIMIT) {
                continue;
            }
            int x = at.x() + order.x(index);
            int z = at.z() + order.z(index);
            if (!knows(x, y, z) && Game.hasChunk(player, x, z)) {
                settled = 0;
                if (show(x, y, z)) {
                    sends--;
                }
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
        known.add(x, y, z);
        if (first) {
            cubes.sender().sendHeights(player, column);
        }
        return cubes.sender().sendSection(player, column, y, cube);
    }

    /** Tells the client to drop what is now too high or too low, and forgets the chunks it no longer has. */
    void prune() {
        if (order == null) {
            return;
        }
        known.prune(player, SectionPos.blockToSectionCoord(player.getBlockY()), order.vertical + MARGIN);
    }
}
