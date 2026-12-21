package oas.dreyka.boundlessheights.server;

import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.cube.scan.HeightScan;
import oas.dreyka.boundlessheights.cube.scan.SkyScan;
import oas.dreyka.boundlessheights.light.CubeArrivals;
import oas.dreyka.boundlessheights.planet.WorldGround;
import oas.dreyka.boundlessheights.server.view.CubeSender;
import oas.dreyka.boundlessheights.storage.CubeData;
import oas.dreyka.boundlessheights.storage.CubeLoader;

/** Puts loaded cubes in their column, with the heights, the creatures, the points of interest and the light that come with them. */
final class CubeInstaller {
    private static final int INSTALLS_PER_TICK = 96;

    private final ServerLevel level;
    private final WorldGround ground;
    private final CubeSender sender;
    private final Long2ObjectMap<CubeColumn> active;
    private final Map<CubeColumn, List<Cube>> waitingForLight = new LinkedHashMap<>();

    CubeInstaller(ServerLevel level, WorldGround ground, CubeSender sender, Long2ObjectMap<CubeColumn> active) {
        this.level = level;
        this.ground = ground;
        this.sender = sender;
        this.active = active;
    }

    /** Puts in place what was read or made in the background since the last tick. */
    void installReady(CubeLoader loader) {
        for (int i = 0; i < INSTALLS_PER_TICK; i++) {
            CubeLoader.Ready next = loader.next();
            if (next == null) {
                return;
            }
            CubeColumn column = next.column();
            ChunkPos pos = column.chunk().getPos();
            if (column.peek(next.y()) != null || level.getChunkSource().getChunkNow(ChunkPlace.x(pos), ChunkPlace.z(pos)) != column.chunk()) {
                continue;
            }
            if (next.data() != null) {
                install(column, next.data());
            } else {
                column.stored().forget(next.y());
            }
        }
    }

    void install(CubeColumn column, CubeData data) {
        Cube cube = data.cube();
        ChunkPos chunk = column.chunk().getPos();
        column.put(cube);
        active.put(ChunkPlace.key(chunk), column);
        SectionPos pos = SectionPos.of(chunk, cube.y());
        IntList changedSky = SkyScan.include(column, cube);
        HeightScan.include(column, cube);
        if (!changedSky.isEmpty()) {
            sender.heightsChanged(column);
        }
        data.restoreInto(level, column.chunk());
        level.getPoiManager().checkConsistencyWithBlocks(pos, cube.section());
        if (cube.section().hasOnlyAir()) {
            cube.setLit();
        } else {
            ((CubeArrivals) level.getLightEngine()).boundlessheights$cubeLoaded(pos, cube.section());
            waitingForLight.computeIfAbsent(column, key -> new ArrayList<>()).add(cube);
        }
        int[] sky = column.sky();
        for (int index : changedSky) {
            checkLight(chunk, index, sky[index] == Integer.MIN_VALUE ? pos.minBlockY() : sky[index]);
        }
    }

    private void checkLight(ChunkPos chunk, int index, int y) {
        level.getLightEngine().checkBlock(SectionPos.of(chunk, 0).origin().offset(index & 15, y, index >> 4));
    }

    /** The game lit a new chunk down to the ground of the world, through the planets above it. */
    void lightPlanets(LevelChunk chunk, CubeColumn column) {
        ChunkPos pos = chunk.getPos();
        if (column.sky() != null || !ground.hasPlanets(ChunkPlace.x(pos), ChunkPlace.z(pos))) {
            return;
        }
        column.widen();
        sender.heightsChanged(column);
        int[] sky = column.sky();
        for (int index = 0; index < sky.length; index++) {
            if (sky[index] != Integer.MIN_VALUE) {
                checkLight(pos, index, sky[index]);
            }
        }
    }

    /** Tells the cubes put in place since the last call that they are lit, once the light engine is done with them. */
    void followLight() {
        waitingForLight.forEach((column, cubes) -> {
            ChunkPos pos = column.chunk().getPos();
            Game.afterLight(level, ChunkPlace.x(pos), ChunkPlace.z(pos), () -> cubes.forEach(Cube::setLit));
        });
        waitingForLight.clear();
    }

    void forget(CubeColumn column) {
        waitingForLight.remove(column);
    }
}
