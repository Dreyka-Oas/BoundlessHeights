package oas.dreyka.boundlessheights.client;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LevelLightEngine;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.net.LayerBytes;

/** Hands the light sent by the server to the light engine of the client, and takes it back. Client thread only. */
final class ClientLight {
    private final ClientLevel level;
    /** Section heights holding light in each chunk, with or without blocks. */
    private final Long2ObjectOpenHashMap<IntOpenHashSet> lit = new Long2ObjectOpenHashMap<>();

    ClientLight(ClientLevel level) {
        this.level = level;
    }

    /** @param empty no block in that section */
    void show(SectionPos pos, byte[] sky, byte[] light, boolean empty) {
        lit.computeIfAbsent(ChunkPlace.key(pos.x(), pos.z()), key -> new IntOpenHashSet()).add(pos.y());
        level.queueLightUpdate(() -> {
            LevelLightEngine engine = level.getLightEngine();
            if (sky.length > 0) {
                engine.queueSectionData(LightLayer.SKY, pos, LayerBytes.restore(sky));
            }
            if (light.length > 0) {
                engine.queueSectionData(LightLayer.BLOCK, pos, LayerBytes.restore(light));
            }
            engine.updateSectionStatus(pos, empty);
            level.setSectionDirtyWithNeighbors(pos.x(), pos.y(), pos.z());
        });
    }

    void forget(SectionPos pos) {
        IntOpenHashSet heights = lit.get(ChunkPlace.key(pos.x(), pos.z()));
        if (heights != null && heights.remove(pos.y())) {
            drop(pos);
        }
    }

    void forgetColumn(int x, int z) {
        IntOpenHashSet heights = lit.remove(ChunkPlace.key(x, z));
        if (heights != null) {
            heights.forEach((int y) -> drop(SectionPos.of(x, y, z)));
        }
    }

    private void drop(SectionPos pos) {
        level.queueLightUpdate(() -> {
            LevelLightEngine engine = level.getLightEngine();
            engine.queueSectionData(LightLayer.SKY, pos, null);
            engine.queueSectionData(LightLayer.BLOCK, pos, null);
            engine.updateSectionStatus(pos, true);
        });
    }
}
