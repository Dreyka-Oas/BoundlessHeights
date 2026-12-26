package oas.dreyka.boundlesscosmos.storage;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunkSection;
import oas.dreyka.boundlesscosmos.BoundlessCosmos;
import oas.dreyka.boundlesscosmos.compat.Game;
import oas.dreyka.boundlesscosmos.cube.pos.ChunkPlace;
import oas.dreyka.boundlesscosmos.cube.Cube;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import oas.dreyka.boundlesscosmos.cube.pos.WidePos;
import oas.dreyka.boundlesscosmos.gen.DeepGenerator;
import oas.dreyka.boundlesscosmos.planet.WorldGround;

/**
 * Reads saved cubes and makes the ground nobody visited yet.
 *
 * <p>Both happen on workers; the world thread collects the results with {@link #next}.
 */
public final class CubeLoader {
    private static final int MAX_IN_FLIGHT = 512;

    /** A cube back from a worker. No data = nothing readable was left of it. */
    public record Ready(CubeColumn column, int y, CubeData data) {
    }

    private final ServerLevel level;
    private final WorldGround ground;
    private final DeepGenerator generator;
    private final CubeStore store;
    private final LongOpenHashSet inFlight = new LongOpenHashSet();
    private final ConcurrentLinkedQueue<Ready> ready = new ConcurrentLinkedQueue<>();

    public CubeLoader(ServerLevel level, WorldGround ground, DeepGenerator generator, CubeStore store) {
        this.level = level;
        this.ground = ground;
        this.generator = generator;
        this.store = store;
    }

    private boolean exists(CubeColumn column, int sectionY) {
        return Math.abs(sectionY) < WidePos.SECTION_LIMIT
            && (column.stored().contains(sectionY) || ground.isMade(ChunkPlace.x(column.chunk().getPos()), sectionY, ChunkPlace.z(column.chunk().getPos())));
    }

    /** Loads a cube at once, or answers null when there is nothing there. */
    public CubeData load(CubeColumn column, int sectionY) {
        if (!exists(column, sectionY)) {
            return null;
        }
        ChunkPos pos = column.chunk().getPos();
        CompoundTag tag = column.stored().contains(sectionY) ? store.read(ChunkPlace.x(pos), sectionY, ChunkPlace.z(pos)).join() : null;
        return build(pos, sectionY, tag);
    }

    /** Starts loading a cube in the background. Returns false when there is nothing to load there. */
    public boolean request(CubeColumn column, int sectionY) {
        if (!exists(column, sectionY)) {
            return false;
        }
        ChunkPos pos = column.chunk().getPos();
        long key = SectionPos.asLong(ChunkPlace.x(pos), sectionY, ChunkPlace.z(pos));
        if (inFlight.size() >= MAX_IN_FLIGHT || !inFlight.add(key)) {
            return true;
        }
        CompletableFuture<CompoundTag> saved = column.stored().contains(sectionY)
            ? store.read(ChunkPlace.x(pos), sectionY, ChunkPlace.z(pos))
            : CompletableFuture.completedFuture(null);
        saved.thenApplyAsync(tag -> build(pos, sectionY, tag), Game.workers())
            .whenComplete((data, error) -> {
                if (error != null) {
                    BoundlessCosmos.LOGGER.error("Could not make cube {} {} {}", ChunkPlace.x(pos), sectionY, ChunkPlace.z(pos), error);
                }
                ready.add(new Ready(column, sectionY, data));
            });
        return true;
    }

    /** The next cube back from the workers, or null. */
    public Ready next() {
        Ready next = ready.poll();
        if (next != null) {
            ChunkPos pos = next.column().chunk().getPos();
            inFlight.remove(SectionPos.asLong(ChunkPlace.x(pos), next.y(), ChunkPlace.z(pos)));
        }
        return next;
    }

    /** Any thread. Null when the cube was announced but nothing readable is left of it. */
    private CubeData build(ChunkPos pos, int sectionY, CompoundTag tag) {
        int x = ChunkPlace.x(pos);
        int z = ChunkPlace.z(pos);
        CubeData data = tag == null ? null : CubeData.read(level, sectionY, tag);
        if (tag != null && data == null) {
            store.keepDamaged(x, sectionY, z);
        }
        if (data != null || !ground.isMade(x, sectionY, z)) {
            return data;
        }
        LevelChunkSection section = Game.emptySection(level);
        if (ground.isDeep(x, sectionY, z)) {
            generator.fill(section, x, sectionY, z);
        }
        ground.fillPlanets(section, x, sectionY, z);
        return CubeData.of(new Cube(sectionY, section));
    }
}
