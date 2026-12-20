package oas.dreyka.boundlessheights.server;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFile;
import oas.dreyka.boundlessheights.BoundlessHeights;
import oas.dreyka.boundlessheights.compat.Game;

/**
 * Cubes on disk, in the game's own region file format. One file holds 16 x 4 x 16 cubes, the 1024 places of a region.
 *
 * <p>One thread does all the reading and writing, in order: a cube read right after being written is never stale.
 */
final class CubeStore implements AutoCloseable {
    private static final int MAX_OPEN_FILES = 64;

    private final Path folder;
    private final Level level;
    private final String worldName;
    private final ExecutorService worker;
    private final LinkedHashMap<Path, RegionFile> open = new LinkedHashMap<>(16, 0.75F, true);

    CubeStore(Level level, String worldName, Path folder) {
        this.folder = folder;
        this.level = level;
        this.worldName = worldName;
        this.worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "Boundless Heights cubes " + folder.getParent().getFileName());
            thread.setDaemon(true);
            return thread;
        });
    }

    /** The saved cube, or null when there is none. */
    CompletableFuture<CompoundTag> read(int x, int y, int z) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                RegionFile file = file(x, y, z, false);
                if (file == null) {
                    return null;
                }
                try (DataInputStream input = file.getChunkDataInputStream(place(x, y, z))) {
                    return input == null ? null : NbtIo.read(input);
                }
            } catch (IOException e) {
                BoundlessHeights.LOGGER.error("Could not read cube {} {} {}", x, y, z, e);
                return null;
            }
        }, worker);
    }

    void write(int x, int y, int z, CompoundTag tag) {
        worker.execute(() -> {
            try (DataOutputStream output = file(x, y, z, true).getChunkDataOutputStream(place(x, y, z))) {
                NbtIo.write(tag, output);
            } catch (IOException e) {
                BoundlessHeights.LOGGER.error("Could not save cube {} {} {}", x, y, z, e);
            }
        });
    }

    /** Waits until everything asked so far is on disk. */
    void flush() {
        CompletableFuture.runAsync(() -> {
            for (Map.Entry<Path, RegionFile> entry : open.entrySet()) {
                try {
                    entry.getValue().flush();
                } catch (IOException e) {
                    BoundlessHeights.LOGGER.error("Could not flush {}", entry.getKey(), e);
                }
            }
        }, worker).join();
    }

    @Override
    public void close() {
        CompletableFuture.runAsync(() -> {
            open.forEach(CubeStore::closeFile);
            open.clear();
        }, worker).join();
        worker.shutdown();
    }

    private RegionFile file(int x, int y, int z, boolean create) throws IOException {
        Path layer = folder.resolve("y." + (y >> 2));
        Path path = layer.resolve("r." + (x >> 4) + "." + (z >> 4) + ".mca");
        RegionFile file = open.get(path);
        if (file != null) {
            return file;
        }
        if (!create && !Files.exists(path)) {
            return null;
        }
        Files.createDirectories(layer);
        if (open.size() >= MAX_OPEN_FILES) {
            Map.Entry<Path, RegionFile> oldest = open.entrySet().iterator().next();
            open.remove(oldest.getKey());
            closeFile(oldest.getKey(), oldest.getValue());
        }
        file = Game.openRegion(level, worldName, path, layer);
        open.put(path, file);
        return file;
    }

    /** The game stores 32 x 32 chunks per file; two bits of the height take the place of the fifth bit of x and z. */
    private static ChunkPos place(int x, int y, int z) {
        return new ChunkPos((x >> 4) * 32 + (x & 15 | (y & 1) << 4), (z >> 4) * 32 + (z & 15 | (y >> 1 & 1) << 4));
    }

    private static void closeFile(Path path, RegionFile file) {
        try {
            file.close();
        } catch (IOException e) {
            BoundlessHeights.LOGGER.error("Could not close {}", path, e);
        }
    }
}
