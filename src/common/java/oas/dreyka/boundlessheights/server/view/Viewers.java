package oas.dreyka.boundlessheights.server.view;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.net.Network;
import oas.dreyka.boundlessheights.net.message.HomeMessage;
import oas.dreyka.boundlessheights.server.ServerCubes;

/** The players of one world, with what each of them has been sent. */
public final class Viewers {
    private final ServerCubes cubes;
    private final Map<ServerPlayer, PlayerView> views = new LinkedHashMap<>();

    public Viewers(ServerCubes cubes) {
        this.cubes = cubes;
    }

    public void update() {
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

    public void forgetColumn(ServerPlayer player, ChunkPos chunk) {
        PlayerView view = views.get(player);
        if (view != null) {
            view.forgetColumn(ChunkPlace.key(chunk));
        }
    }

    public void prune() {
        views.values().forEach(PlayerView::prune);
    }

    public boolean isNear(int x, int y, int z) {
        for (PlayerView view : views.values()) {
            if (view.keeps(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    public boolean livesAt(int x, int y, int z, int height) {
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
