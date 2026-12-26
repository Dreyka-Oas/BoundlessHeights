package oas.dreyka.boundlesscosmos.server;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlesscosmos.cube.pos.ChunkPlace;
import oas.dreyka.boundlesscosmos.cube.Cube;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import oas.dreyka.boundlesscosmos.cube.CubeContents;
import oas.dreyka.boundlesscosmos.storage.CubeData;
import oas.dreyka.boundlesscosmos.storage.CubeStore;

/** Saves the cubes of one world and drops those nobody needs. World thread only. */
final class CubeKeeper {
    private static final int SWEEP_TICKS = 20;

    private final ServerCubes cubes;
    private final ServerLevel level;
    private final CubeStore store;
    private final Long2ObjectMap<CubeColumn> active;

    CubeKeeper(ServerCubes cubes, CubeStore store, Long2ObjectMap<CubeColumn> active) {
        this.cubes = cubes;
        this.level = cubes.serverLevel();
        this.store = store;
        this.active = active;
    }

    private void save(CubeColumn column, Cube cube) {
        if (!cube.isUnsaved() && !hasLivingContent(column, cube)) {
            return;
        }
        ChunkPos pos = column.chunk().getPos();
        // Marked before the write, so that a failure or a change made meanwhile marks it again.
        cube.setUnsaved(false);
        store.write(ChunkPlace.x(pos), cube.y(), ChunkPlace.z(pos), CubeData.write(level, column.chunk(), cube), () -> cube.setUnsaved(true));
        if (!column.stored().isListed()) {
            column.stored().setListed(true);
            store.writeList(pos, column.stored().toIntArray(), () -> {
                column.stored().setListed(false);
                cube.setUnsaved(true);
            });
        }
    }

    /** Chests, furnaces and planned ticks change without any block changing. */
    private static boolean hasLivingContent(CubeColumn column, Cube cube) {
        return column.stored().contains(cube.y())
            && (column.chunk().getBlockTicks().count() > 0 || column.chunk().getFluidTicks().count() > 0
                || !CubeContents.blockEntitiesIn(column.chunk(), cube.y()).isEmpty());
    }

    private void unload(CubeColumn column, Cube cube) {
        save(column, cube);
        SectionPos pos = SectionPos.of(column.chunk().getPos(), cube.y());
        CubeContents.removeFrom(column.chunk(), cube.y());
        column.remove(cube.y());
        ((PoiSections<?>) level.getPoiManager()).boundlesscosmos$forget(pos.asLong());
        level.getLightEngine().updateSectionStatus(pos, true);
        cubes.sender().light().forget(pos);
    }

    /** The whole chunk leaves memory. */
    void unloadColumn(LevelChunk chunk) {
        CubeColumn column = active.remove(ChunkPlace.key(chunk.getPos()));
        if (column != null) {
            for (Cube cube : List.copyOf(column.cubes())) {
                unload(column, cube);
            }
            cubes.installer().forget(column);
            cubes.sender().forget(column);
        }
    }

    void saveAll(boolean flush) {
        for (CubeColumn column : active.values()) {
            for (Cube cube : column.cubes()) {
                save(column, cube);
            }
        }
        if (flush) {
            store.flush();
        }
    }

    /** Drops the cubes nobody needs any more, one part of the chunks per tick. */
    void sweep() {
        long now = level.getGameTime();
        int turn = (int) Math.floorMod(now, (long) SWEEP_TICKS);
        List<CubeColumn> emptied = new ArrayList<>();
        for (Long2ObjectMap.Entry<CubeColumn> entry : active.long2ObjectEntrySet()) {
            if (Math.floorMod(Long.hashCode(entry.getLongKey() * 0x9E3779B97F4A7C15L), SWEEP_TICKS) != turn) {
                continue;
            }
            CubeColumn column = entry.getValue();
            ChunkPos pos = column.chunk().getPos();
            for (Cube cube : List.copyOf(column.cubes())) {
                if (cube.keepUntil() < now && !cubes.viewers().isNear(ChunkPlace.x(pos), cube.y(), ChunkPlace.z(pos))) {
                    unload(column, cube);
                }
            }
            if (column.isEmpty()) {
                emptied.add(column);
            }
        }
        for (CubeColumn column : emptied) {
            active.remove(ChunkPlace.key(column.chunk().getPos()));
        }
        if (turn == 0) {
            cubes.viewers().prune();
            cubes.sender().light().prune();
        }
    }
}
