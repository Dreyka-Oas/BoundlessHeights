package oas.dreyka.boundlessheights.client;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import oas.dreyka.boundlessheights.compat.ClientGame;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.cube.ChunkPlace;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.CubeContents;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import oas.dreyka.boundlessheights.cube.WideHeightmap;
import oas.dreyka.boundlessheights.cube.WidePos;
import oas.dreyka.boundlessheights.net.ColumnMessage;
import oas.dreyka.boundlessheights.net.CubeMessage;
import oas.dreyka.boundlessheights.net.ForgetMessage;
import oas.dreyka.boundlessheights.net.HomeMessage;
import oas.dreyka.boundlessheights.net.LayerBytes;
import oas.dreyka.boundlessheights.net.LightMessage;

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

    public void onHome(HomeMessage message) {
        if (level.dimension().equals(message.dimension())) {
            ground().setHome(message.planet());
            ground().setSky(message.sky());
        }
    }

    public void onColumn(ColumnMessage message) {
        CubeColumn column = column(message.x(), message.z());
        if (column == null) {
            return;
        }
        column.widen();
        column.setSky(message.sky().clone());
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            int[] heights = message.heights().get(entry.getKey());
            if (heights != null) {
                ((WideHeightmap) entry.getValue()).boundlessheights$setWide(heights.clone());
            }
        }
    }

    public void onCube(CubeMessage message) {
        CubeColumn column = column(message.x(), message.z());
        if (column == null) {
            return;
        }
        if (column.peek(message.y()) != null) {
            CubeContents.removeFrom(column.chunk(), message.y());
        }
        LevelChunkSection section = Game.emptySection(level);
        message.readBlocksInto(section);
        Cube cube = new Cube(message.y(), section);
        cube.setLit();
        column.put(cube);
        loadBlockEntities(column.chunk(), message);
        ClientGame.sectionChanged(client(), message.x(), message.y(), message.z(), section.hasOnlyAir());
        showLight(message.x(), message.y(), message.z(), message.sky(), message.light(), section.hasOnlyAir());
    }

    private void loadBlockEntities(LevelChunk chunk, CubeMessage message) {
        if (message.entities().isEmpty()) {
            return;
        }
        BlockPos origin = SectionPos.of(message.x(), message.y(), message.z()).origin();
        for (CubeMessage.Entity sent : message.entities()) {
            BlockPos pos = origin.offset(sent.place() & 15, sent.place() >> 8, sent.place() >> 4 & 15);
            BlockEntity entity = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
            if (entity != null && sent.data() != null && entity.getType() == sent.type()) {
                Game.receiveData(entity, sent.data(), level);
            }
        }
    }

    public void onLight(LightMessage message) {
        CubeColumn column = column(message.x(), message.z());
        if (column != null) {
            Cube cube = column.peek(message.y());
            showLight(message.x(), message.y(), message.z(), message.sky(), message.light(), cube == null || cube.section().hasOnlyAir());
        }
    }

    private void showLight(int x, int y, int z, byte[] sky, byte[] light, boolean empty) {
        lit.computeIfAbsent(ChunkPlace.key(x, z), key -> new IntOpenHashSet()).add(y);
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

    public void onForget(ForgetMessage message) {
        CubeColumn column = column(message.x(), message.z());
        if (column == null) {
            return;
        }
        IntOpenHashSet withLight = lit.get(ChunkPlace.key(message.x(), message.z()));
        for (int y : message.heights()) {
            if (column.peek(y) != null) {
                CubeContents.removeFrom(column.chunk(), y);
                column.remove(y);
                ClientGame.sectionChanged(client(), message.x(), y, message.z(), true);
            }
            if (withLight != null && withLight.remove(y)) {
                dropLight(message.x(), y, message.z());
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
            ClientGame.sectionChanged(client(), ChunkPlace.x(chunk), cube.y(), ChunkPlace.z(chunk), true);
        }
        IntOpenHashSet withLight = lit.remove(ChunkPlace.key(chunk));
        if (withLight != null) {
            withLight.forEach((int y) -> dropLight(ChunkPlace.x(chunk), y, ChunkPlace.z(chunk)));
        }
    }
}
