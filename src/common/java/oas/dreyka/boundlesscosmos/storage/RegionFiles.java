package oas.dreyka.boundlesscosmos.storage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFile;
import oas.dreyka.boundlesscosmos.BoundlessCosmos;
import oas.dreyka.boundlesscosmos.compat.Game;

/** Files in the game's own region format, 1024 places each. The last ones used stay open. Any thread. */
final class RegionFiles implements AutoCloseable {
    private static final int MAX_OPEN_FILES = 64;

    private final Level level;
    private final String worldName;
    private final LinkedHashMap<Path, RegionFile> open = new LinkedHashMap<>(16, 0.75F, true);

    RegionFiles(Level level, String worldName) {
        this.level = level;
        this.worldName = worldName;
    }

    /** What is saved at this place of the file, or null when there is nothing. */
    synchronized CompoundTag read(Path path, ChunkPos place) throws IOException {
        if (!open.containsKey(path) && !Files.exists(path)) {
            return null;
        }
        RegionFile file = file(path);
        if (!file.hasChunk(place)) {
            return null;
        }
        CompoundTag tag = null;
        try (DataInputStream input = file.getChunkDataInputStream(place)) {
            tag = input == null ? null : NbtIo.read(input);
        } finally {
            if (tag == null) {
                keepDamaged(path, place);
            }
        }
        return tag;
    }

    /** Copies the file aside: what it holds at this place makes no sense. */
    synchronized void keepDamaged(Path path, ChunkPos place) {
        DamagedFiles.keepUnreadable(path, place);
    }

    synchronized void write(Path path, ChunkPos place, CompoundTag tag) throws IOException {
        try (DataOutputStream output = file(path).getChunkDataOutputStream(place)) {
            NbtIo.write(tag, output);
        }
    }

    synchronized void flush() {
        for (Map.Entry<Path, RegionFile> entry : open.entrySet()) {
            try {
                entry.getValue().flush();
            } catch (IOException e) {
                BoundlessCosmos.LOGGER.error("Could not flush {}", entry.getKey(), e);
            }
        }
    }

    @Override
    public synchronized void close() {
        open.forEach(RegionFiles::closeFile);
        open.clear();
    }

    private RegionFile file(Path path) throws IOException {
        RegionFile file = open.get(path);
        if (file != null) {
            return file;
        }
        Files.createDirectories(path.getParent());
        if (open.size() >= MAX_OPEN_FILES) {
            Map.Entry<Path, RegionFile> oldest = open.entrySet().iterator().next();
            open.remove(oldest.getKey());
            closeFile(oldest.getKey(), oldest.getValue());
        }
        DamagedFiles.checkIndex(path);
        file = Game.openRegion(level, worldName, path, path.getParent());
        open.put(path, file);
        return file;
    }

    private static void closeFile(Path path, RegionFile file) {
        try {
            file.close();
        } catch (IOException e) {
            BoundlessCosmos.LOGGER.error("Could not close {}", path, e);
        }
    }
}
