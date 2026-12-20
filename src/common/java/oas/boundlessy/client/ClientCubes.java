package oas.boundlessy.client;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.storage.TagValueInput;
import oas.boundlessy.BoundlessY;
import oas.boundlessy.cube.Cube;
import oas.boundlessy.cube.CubeColumn;
import oas.boundlessy.cube.CubeContents;
import oas.boundlessy.cube.LevelCubes;
import oas.boundlessy.cube.WideHeightmap;
import oas.boundlessy.cube.WidePos;
import oas.boundlessy.net.ColumnPayload;
import oas.boundlessy.net.CubePayload;
import oas.boundlessy.net.FloorPayload;
import oas.boundlessy.net.ForgetPayload;
import oas.boundlessy.net.LayerBytes;
import oas.boundlessy.net.LightPayload;

/** The cubes the server has sent to this player. Client thread only. */
public final class ClientCubes extends LevelCubes {
    /** The world on screen; also read by the thread that decides which sections are visible. */
    private static volatile ClientCubes current;

    private final boolean enabled = !WidePos.isVanillaWire();
    /** Section heights holding light in each chunk, with or without blocks. */
    private final Long2ObjectOpenHashMap<IntOpenHashSet> lit = new Long2ObjectOpenHashMap<>();

    public ClientCubes(Level level) {
        super(level);
        current = this;
    }

    /** True when the world on screen comes from a server with the mod. */
    public static boolean isActive() {
        ClientCubes cubes = current;
        return cubes != null && cubes.enabled;
    }

    /** True for a section the game does not know about: one that holds blocks only when the server sent a cube. */
    public static boolean isOuter(int sectionY) {
        ClientCubes cubes = current;
        return cubes != null && cubes.enabled && cubes.isOutside(sectionY);
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    private ClientLevel client() {
        return (ClientLevel) level;
    }

    private CubeColumn column(int x, int z) {
        LevelChunk chunk = client().getChunkSource().getChunk(x, z, false);
        return chunk == null ? null : CubeColumn.of(chunk);
    }

    public void onFloor(FloorPayload payload) {
        if (level.dimension().identifier().equals(payload.dimension())) {
            setFloor(payload.floor());
        }
    }

    public void onColumn(ColumnPayload payload) {
        CubeColumn column = column(payload.x(), payload.z());
        if (column == null) {
            return;
        }
        column.widen();
        column.setSky(payload.sky().clone());
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            int[] heights = payload.heights().get(entry.getKey());
            if (heights != null) {
                ((WideHeightmap) entry.getValue()).boundlessy$setWide(heights.clone());
            }
        }
    }

    public void onCube(CubePayload payload) {
        CubeColumn column = column(payload.x(), payload.z());
        if (column == null) {
            return;
        }
        if (column.peek(payload.y()) != null) {
            CubeContents.removeFrom(column.chunk(), payload.y());
        }
        LevelChunkSection section = new LevelChunkSection(level.palettedContainerFactory());
        payload.readBlocksInto(section);
        Cube cube = new Cube(payload.y(), section);
        cube.setLit();
        column.put(cube);
        loadBlockEntities(column.chunk(), payload);
        client().getChunkSource().onSectionEmptinessChanged(payload.x(), payload.y(), payload.z(), section.hasOnlyAir());
        showLight(payload.x(), payload.y(), payload.z(), payload.sky(), payload.light(), section.hasOnlyAir());
    }

    private void loadBlockEntities(LevelChunk chunk, CubePayload payload) {
        if (payload.entities().isEmpty()) {
            return;
        }
        BlockPos origin = SectionPos.of(payload.x(), payload.y(), payload.z()).origin();
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(chunk.problemPath(), BoundlessY.LOGGER)) {
            for (CubePayload.Entity sent : payload.entities()) {
                BlockPos pos = origin.offset(sent.place() & 15, sent.place() >> 8, sent.place() >> 4 & 15);
                BlockEntity entity = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
                if (entity != null && sent.data() != null && entity.getType() == sent.type()) {
                    entity.loadWithComponents(TagValueInput.create(reporter.forChild(entity.problemPath()), level.registryAccess(), sent.data()));
                }
            }
        }
    }

    public void onLight(LightPayload payload) {
        CubeColumn column = column(payload.x(), payload.z());
        if (column != null) {
            Cube cube = column.peek(payload.y());
            showLight(payload.x(), payload.y(), payload.z(), payload.sky(), payload.light(), cube == null || cube.section().hasOnlyAir());
        }
    }

    private void showLight(int x, int y, int z, byte[] sky, byte[] light, boolean empty) {
        lit.computeIfAbsent(ChunkPos.pack(x, z), key -> new IntOpenHashSet()).add(y);
        client().queueLightUpdate(() -> {
            LevelLightEngine engine = level.getLightEngine();
            SectionPos pos = SectionPos.of(x, y, z);
            if (sky.length > 0) {
                engine.queueSectionData(LightLayer.SKY, pos, LayerBytes.restore(sky));
            }
            if (light.length > 0) {
                engine.queueSectionData(LightLayer.BLOCK, pos, LayerBytes.restore(light));
            }
            engine.updateSectionStatus(pos, empty);
            client().setSectionDirtyWithNeighbors(x, y, z);
        });
    }

    public void onForget(ForgetPayload payload) {
        CubeColumn column = column(payload.x(), payload.z());
        if (column == null) {
            return;
        }
        IntOpenHashSet withLight = lit.get(ChunkPos.pack(payload.x(), payload.z()));
        for (int y : payload.heights()) {
            if (column.peek(y) != null) {
                CubeContents.removeFrom(column.chunk(), y);
                column.remove(y);
                client().getChunkSource().onSectionEmptinessChanged(payload.x(), y, payload.z(), true);
            }
            if (withLight != null && withLight.remove(y)) {
                dropLight(payload.x(), y, payload.z());
            }
        }
    }

    private void dropLight(int x, int y, int z) {
        client().queueLightUpdate(() -> {
            LevelLightEngine engine = level.getLightEngine();
            SectionPos pos = SectionPos.of(x, y, z);
            engine.queueSectionData(LightLayer.SKY, pos, null);
            engine.queueSectionData(LightLayer.BLOCK, pos, null);
            engine.updateSectionStatus(pos, true);
        });
    }

    /** The chunk leaves the client, or is about to be sent again from nothing. */
    @Override
    public void onCleared(CubeColumn column) {
        ChunkPos chunk = column.chunk().getPos();
        for (Cube cube : column.cubes()) {
            client().getChunkSource().onSectionEmptinessChanged(chunk.x(), cube.y(), chunk.z(), true);
        }
        IntOpenHashSet withLight = lit.remove(chunk.pack());
        if (withLight != null) {
            withLight.forEach((int y) -> dropLight(chunk.x(), y, chunk.z()));
        }
    }
}
