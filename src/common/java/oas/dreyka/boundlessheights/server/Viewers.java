package oas.dreyka.boundlessheights.server;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import oas.dreyka.boundlessheights.cube.ChunkPlace;
import oas.dreyka.boundlessheights.net.HomeMessage;
import oas.dreyka.boundlessheights.net.Network;

/** The players of one world, with what each of them has been sent. */
final class Viewers {
    private final ServerCubes cubes;
    private final Map<ServerPlayer, PlayerView> views = new LinkedHashMap<>();

    Viewers(ServerCubes cubes) {
        this.cubes = cubes;
    }

    void update() {
        views.keySet().removeIf(player -> player.isRemoved() || player.level() != cubes.serverLevel());
        for (ServerPlayer player : cubes.serverLevel().players()) {
            PlayerView view = views.get(player);
            if (view == null) {
                view = new PlayerView(cubes, player);
                views.put(player, view);
                Network.send(player, new HomeMessage(cubes.serverLevel().dimension(), cubes.ground().home(), cubes.ground().sky()));
            }
            view.update();
        }
    }

    void forgetColumn(ServerPlayer player, ChunkPos chunk) {
        PlayerView view = views.get(player);
        if (view != null) {
            view.forgetColumn(ChunkPlace.key(chunk));
        }
    }

    void prune() {
        views.values().forEach(PlayerView::prune);
    }

    boolean isNear(int x, int y, int z) {
        for (PlayerView view : views.values()) {
            if (view.keeps(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    boolean livesAt(int x, int y, int z, int height) {
        for (PlayerView view : views.values()) {
            if (view.livesAt(x, y, z, height)) {
                return true;
            }
        }
        return false;
    }

    boolean isKnown(long section) {
        for (PlayerView view : views.values()) {
            if (view.knows(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section))) {
                return true;
            }
        }
        return false;
    }

    List<ServerPlayer> knowing(long section) {
        List<ServerPlayer> players = new ArrayList<>();
        for (PlayerView view : views.values()) {
            if (view.knows(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section))) {
                players.add(view.player());
            }
        }
        return players;
    }

    List<ServerPlayer> knowingColumn(ChunkPos chunk) {
        List<ServerPlayer> players = new ArrayList<>();
        for (PlayerView view : views.values()) {
            if (view.knowsColumn(ChunkPlace.x(chunk), ChunkPlace.z(chunk))) {
                players.add(view.player());
            }
        }
        return players;
    }
}
