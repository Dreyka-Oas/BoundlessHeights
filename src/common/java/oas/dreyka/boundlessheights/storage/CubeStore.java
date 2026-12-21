package oas.dreyka.boundlessheights.storage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlessheights.BoundlessHeights;
import oas.dreyka.boundlessheights.cube.ChunkPlace;

/**
 * Cubes on disk, in the game's own region file format. One file holds 16 x 4 x 16 cubes, the 1024 places of a region.
 *
 * <p>One thread does all the reading and writing of cubes, in order: a cube read right after being written is never
 * stale.
 *
 * <p>The folder "columns" lists the cubes of each chunk. The chunk file has that list too, but the plain game drops it
 * when someone opens the world without the mod: this copy is what finds the cubes again.
 */
public final class CubeStore implements AutoCloseable {
    private static final String CUBES = "cubes";
    /** Ending of the game's own region files. */
    private static final String REGION = ".mca";

    private final Path folder;
    private final RegionFiles cubes;
    private final RegionFiles columns;
    private final ExecutorService worker;

    public CubeStore(Level level, String worldName, Path folder) {
        this.folder = folder;
        this.cubes = new RegionFiles(level, worldName);
        this.columns = new RegionFiles(level, worldName);
        this.worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "Boundless Heights cubes " + folder.getParent().getFileName());
            thread.setDaemon(true);
            return thread;
        });
    }

    /** The saved cube, or null when there is none. */
    public CompletableFuture<CompoundTag> read(int x, int y, int z) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return cubes.read(cubeFile(x, y, z), place(x, y, z));
            } catch (IOException e) {
                BoundlessHeights.LOGGER.error("Could not read cube {} {} {}", x, y, z, e);
                return null;
            }
        }, worker);
    }

    public void write(int x, int y, int z, CompoundTag tag) {
        worker.execute(() -> {
            try {
                cubes.write(cubeFile(x, y, z), place(x, y, z), tag);
            } catch (IOException e) {
                BoundlessHeights.LOGGER.error("Could not save cube {} {} {}", x, y, z, e);
            }
        });
    }

    /** Heights of the cubes saved in this chunk. Read at once: nearly always there is no file, or nothing in it. */
    public int[] readList(ChunkPos chunk) {
        try {
            CompoundTag tag = columns.read(listFile(chunk), chunk);
            return tag != null && tag.get(CUBES) instanceof IntArrayTag list ? list.getAsIntArray() : new int[0];
        } catch (IOException e) {
            BoundlessHeights.LOGGER.error("Could not read the list of cubes of chunk {}", chunk, e);
            return new int[0];
        }
    }

    public void writeList(ChunkPos chunk, int[] heights) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray(CUBES, heights);
        worker.execute(() -> {
            try {
                columns.write(listFile(chunk), chunk, tag);
            } catch (IOException e) {
                BoundlessHeights.LOGGER.error("Could not save the list of cubes of chunk {}", chunk, e);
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
        return folder.resolve("y." + (y >> 2)).resolve("r." + (x >> 4) + "." + (z >> 4) + REGION);
    }

    private Path listFile(ChunkPos chunk) {
        return folder.resolve("columns").resolve("r." + (ChunkPlace.x(chunk) >> 5) + "." + (ChunkPlace.z(chunk) >> 5) + REGION);
    }

    /** The game stores 32 x 32 chunks per file; two bits of the height take the place of the fifth bit of x and z. */
    private static ChunkPos place(int x, int y, int z) {
        return new ChunkPos((x >> 4) * 32 + (x & 15 | (y & 1) << 4), (z >> 4) * 32 + (z & 15 | (y >> 1 & 1) << 4));
    }
}
