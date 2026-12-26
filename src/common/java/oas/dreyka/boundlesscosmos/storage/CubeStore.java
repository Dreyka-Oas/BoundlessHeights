package oas.dreyka.boundlesscosmos.storage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlesscosmos.BoundlessCosmos;
import oas.dreyka.boundlesscosmos.cube.pos.ChunkPlace;

/**
 * Cubes on disk, in the game's own region file format. One file holds 16 x 4 x 16 cubes, the 1024 places of a region.
 *
 * <p>One thread does all the reading and writing of cubes, in order: a cube read right after being written is never
 * stale.
 *
 * <p>A damaged file makes the game throw more than IOException: whatever happens while reading or writing is logged, and
 * costs that cube only. The damaged file is copied aside first ({@link DamagedFiles}).
 *
 * <p>The folder "columns" lists the cubes of each chunk. The chunk file has that list too, but the plain game drops it
 * when someone opens the world without the mod: this copy is what finds the cubes again.
 */
public final class CubeStore implements AutoCloseable {
    private static final String CUBES = "cubes";
    /** Ending of the game's own region files. */
    private static final String REGION = ".mca";
    private static final int HEIGHT_FOLDER_BITS = 2;
    private static final int CUBE_REGION_BITS = 4;
    private static final int CUBE_REGION_MASK = (1 << CUBE_REGION_BITS) - 1;
    private static final int CHUNK_REGION_BITS = 5;
    private static final int CHUNKS_PER_FILE_SIDE = 1 << CHUNK_REGION_BITS;

    private final Path folder;
    private final RegionFiles cubes;
    private final RegionFiles columns;
    private final ExecutorService worker;

    public CubeStore(Level level, String worldName, Path folder) {
        this.folder = folder;
        this.cubes = new RegionFiles(level, worldName);
        this.columns = new RegionFiles(level, worldName);
        this.worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "Boundless Cosmos cubes " + folder.getParent().getFileName());
            thread.setDaemon(true);
            return thread;
        });
    }

    /** The saved cube, or null when there is none. */
    public CompletableFuture<CompoundTag> read(int x, int y, int z) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return cubes.read(cubeFile(x, y, z), place(x, y, z));
            } catch (IOException | RuntimeException e) {
                BoundlessCosmos.LOGGER.error("Could not read cube {} {} {}", x, y, z, e);
                return null;
            }
        }, worker);
    }

    /** Copies the file of a cube aside, before any write asked from now on: what was read there is not a cube. */
    void keepDamaged(int x, int y, int z) {
        worker.execute(() -> cubes.keepDamaged(cubeFile(x, y, z), place(x, y, z)));
    }

    /** The last action runs on the thread of the files, when nothing could be written. */
    public void write(int x, int y, int z, CompoundTag tag, Runnable onFailure) {
        worker.execute(() -> {
            try {
                cubes.write(cubeFile(x, y, z), place(x, y, z), tag);
            } catch (IOException | RuntimeException e) {
                BoundlessCosmos.LOGGER.error("Could not save cube {} {} {}", x, y, z, e);
                onFailure.run();
            }
        });
    }

    /** Heights of the cubes saved in this chunk. Read at once: nearly always there is no file, or nothing in it. */
    public int[] readList(ChunkPos chunk) {
        try {
            CompoundTag tag = columns.read(listFile(chunk), chunk);
            return tag != null && tag.get(CUBES) instanceof IntArrayTag list ? list.getAsIntArray() : new int[0];
        } catch (IOException | RuntimeException e) {
            BoundlessCosmos.LOGGER.error("Could not read the list of cubes of chunk {}", chunk, e);
            return new int[0];
        }
    }

    /** As for a cube. */
    public void writeList(ChunkPos chunk, int[] heights, Runnable onFailure) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray(CUBES, heights);
        worker.execute(() -> {
            // Most lists are written without having been read since the start: reading copies a damaged one aside.
            readList(chunk);
            try {
                columns.write(listFile(chunk), chunk, tag);
            } catch (IOException | RuntimeException e) {
                BoundlessCosmos.LOGGER.error("Could not save the list of cubes of chunk {}", chunk, e);
                onFailure.run();
            }
        });
    }

    /** Waits until everything asked so far is on disk. */
    public void flush() {
        CompletableFuture.runAsync(() -> {
            cubes.flush();
            columns.flush();
        }, worker).join();
    }

    @Override
    public void close() {
        CompletableFuture.runAsync(() -> {
            cubes.close();
            columns.close();
        }, worker).join();
        worker.shutdown();
    }

    private Path cubeFile(int x, int y, int z) {
        return folder.resolve("y." + (y >> HEIGHT_FOLDER_BITS)).resolve("r." + (x >> CUBE_REGION_BITS) + "." + (z >> CUBE_REGION_BITS) + REGION);
    }

    private Path listFile(ChunkPos chunk) {
        return folder.resolve("columns").resolve("r." + (ChunkPlace.x(chunk) >> CHUNK_REGION_BITS) + "." + (ChunkPlace.z(chunk) >> CHUNK_REGION_BITS) + REGION);
    }

    /** The game stores 32 x 32 chunks per file; two bits of the height take the place of the fifth bit of x and z. */
    private static ChunkPos place(int x, int y, int z) {
        return new ChunkPos((x >> CUBE_REGION_BITS) * CHUNKS_PER_FILE_SIDE + (x & CUBE_REGION_MASK | (y & 1) << CUBE_REGION_BITS),
            (z >> CUBE_REGION_BITS) * CHUNKS_PER_FILE_SIDE + (z & CUBE_REGION_MASK | (y >> 1 & 1) << CUBE_REGION_BITS));
    }
}
