package oas.dreyka.boundlessheights.server.view;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import oas.dreyka.boundlessheights.net.LayerBytes;
import oas.dreyka.boundlessheights.net.message.LightMessage;
import oas.dreyka.boundlessheights.net.Network;

/** Sends the light of cubes when it is not the one the players have already. */
public final class LightSender {
    private final ServerLevel level;
    private final Viewers viewers;
    private final LongOpenHashSet changed = new LongOpenHashSet();
    /** Light last shown to the players: the same objects mean nothing new to send. */
    private final Long2ObjectOpenHashMap<Light> shown = new Long2ObjectOpenHashMap<>();

    /** Both lights of one section, null where there is none. */
    record Light(DataLayer sky, DataLayer block) {
        boolean isMissing() {
            return sky == null && block == null;
        }

        private boolean isSame(Light other) {
            return other != null && other.sky == sky && other.block == block;
        }

        LightMessage message(SectionPos pos) {
            return new LightMessage(pos.x(), pos.y(), pos.z(), LayerBytes.copy(sky), LayerBytes.copy(block));
        }
    }

    LightSender(ServerLevel level, Viewers viewers) {
        this.level = level;
        this.viewers = viewers;
    }

    private Light read(SectionPos pos) {
        return new Light(layer(LightLayer.SKY, pos), layer(LightLayer.BLOCK, pos));
    }

    private DataLayer layer(LightLayer type, SectionPos pos) {
        return level.getLightEngine().getLayerListener(type).getDataLayerData(pos);
    }

    /** The light of a section one more player is about to be sent. */
    Light show(SectionPos pos) {
        Light light = read(pos);
        if (!light.isMissing()) {
            shown.putIfAbsent(pos.asLong(), light);
        }
        return light;
    }

    public void changed(SectionPos pos) {
        changed.add(pos.asLong());
    }

    public void forget(SectionPos pos) {
        shown.remove(pos.asLong());
    }

    /** Drops the light nobody is shown any more. */
    public void prune() {
        shown.keySet().removeIf((long key) -> !viewers.isKnown(key));
    }

    void sendChanges() {
        LongIterator sections = changed.iterator();
        while (sections.hasNext()) {
            long key = sections.nextLong();
            SectionPos pos = SectionPos.of(key);
            Light light = read(pos);
            if (light.isMissing() || light.isSame(shown.get(key))) {
                continue;
            }
            List<ServerPlayer> players = viewers.knowing(key);
            if (!players.isEmpty()) {
                shown.put(key, light);
                LightMessage message = light.message(pos);
                players.forEach(player -> Network.send(player, message));
            }
        }
        changed.clear();
    }
}
