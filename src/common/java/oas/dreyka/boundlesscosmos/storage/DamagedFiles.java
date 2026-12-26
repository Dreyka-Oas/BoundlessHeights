package oas.dreyka.boundlesscosmos.storage;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.minecraft.world.level.ChunkPos;
import oas.dreyka.boundlesscosmos.BoundlessCosmos;

/**
 * Copies a damaged region file beside itself before anything is written over what it still holds. The same damage is
 * copied once, however many times the world is opened.
 *
 * <p>A region file starts with an index: for each of its 1024 places, the first sector (3 bytes) and how many (1 byte).
 */
final class DamagedFiles {
    private static final int SECTOR = 4096;
    private static final int INDEX_ENTRY = 4;
    private static final int FIRST_DATA_SECTOR = 2;
    private static final int PLACES_PER_SIDE = 32;
    private static final String COPY = ".damaged-";

    private DamagedFiles() {
    }

    /** To call before a file is opened: the game forgets the places its index has wrong, then writes over them. */
    static void checkIndex(Path file) throws IOException {
        if (Files.exists(file) && hasWrongIndex(file)) {
            keep(file, null);
        }
    }

    /** To call when a place of the file holds something that cannot be read. */
    static void keepUnreadable(Path file, ChunkPos place) {
        try {
            keep(file, place);
        } catch (IOException e) {
            BoundlessCosmos.LOGGER.error("Could not copy the damaged file {}", file, e);
        }
    }

    private static boolean hasWrongIndex(Path file) throws IOException {
        long size = Files.size(file);
        if (size == 0) {
            return false;
        }
        if (size < (long) FIRST_DATA_SECTOR * SECTOR) {
            return true;
        }
        ByteBuffer index = ByteBuffer.wrap(read(file, 0, SECTOR));
        while (index.hasRemaining()) {
            int entry = index.getInt();
            if (entry != 0 && (firstSector(entry) < FIRST_DATA_SECTOR || sectors(entry) == 0
                || (firstSector(entry) + sectors(entry) - 1L) * SECTOR >= size)) {
                return true;
            }
        }
        return false;
    }

    /** Copies the file, unless a copy already has the same bytes: in the whole file, or at this place of it. */
    private static void keep(Path file, ChunkPos place) throws IOException {
        int number = 1;
        Path copy = copyOf(file, number);
        while (Files.exists(copy)) {
            if (place == null ? Files.mismatch(file, copy) < 0 : Arrays.equals(bytesAt(file, place), bytesAt(copy, place))) {
                return;
            }
            copy = copyOf(file, ++number);
        }
        Files.copy(file, copy);
        BoundlessCosmos.LOGGER.error("The file {} is damaged. A copy of it as it was found is kept in {}", file, copy);
    }

    private static Path copyOf(Path file, int number) {
        return file.resolveSibling(file.getFileName() + COPY + number);
    }

    private static byte[] bytesAt(Path file, ChunkPos place) throws IOException {
        int index = place.getRegionLocalX() + place.getRegionLocalZ() * PLACES_PER_SIDE;
        byte[] entry = read(file, (long) index * INDEX_ENTRY, INDEX_ENTRY);
        if (entry.length < INDEX_ENTRY) {
            return entry;
        }
        int location = ByteBuffer.wrap(entry).getInt();
        return read(file, (long) firstSector(location) * SECTOR, sectors(location) * SECTOR);
    }

    private static int firstSector(int entry) {
        return entry >>> Byte.SIZE;
    }

    private static int sectors(int entry) {
        return entry & 0xFF;
    }

    /** Fewer bytes than asked when the file ends before. */
    private static byte[] read(Path file, long start, int length) throws IOException {
        ByteBuffer bytes = ByteBuffer.allocate(length);
        try (FileChannel channel = FileChannel.open(file)) {
            channel.position(start);
            while (bytes.hasRemaining() && channel.read(bytes) >= 0) {
                continue;
            }
        }
        return Arrays.copyOf(bytes.array(), bytes.position());
    }
}
