package oas.dreyka.boundlessheights.planet;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import oas.dreyka.boundlessheights.BoundlessHeights;

/**
 * Remembers how big the planet of a world is. Chosen once, when the world is created: a world made before the mod, or
 * with another setting, must never be cut.
 */
public final class HomeSize {
    private static final String FILE = "planet.properties";
    private static final String HALF = "half";

    private HomeSize() {
    }

    /** Blocks from the center to each side; 0 = endless, {@link HomePlanet#NOWHERE} = no planet. */
    public static int of(Path folder, boolean newWorld, int wantedHalf) {
        Path file = folder.resolve(FILE);
        if (Files.exists(file)) {
            return read(file);
        }
        int half = newWorld ? wantedHalf & ~15 : 0;
        if (half != 0) {
            write(file, half);
        }
        return half;
    }

    private static int read(Path file) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            properties.load(reader);
            int half = Integer.parseInt(properties.getProperty(HALF, "0").trim()) & ~15;
            return Math.max(HomePlanet.NOWHERE, half);
        } catch (IOException | IllegalArgumentException error) {
            BoundlessHeights.LOGGER.error("Cannot read {}: the planet of this world is taken for endless", file, error);
            return 0;
        }
    }

    private static void write(Path file, int half) {
        Properties properties = new Properties();
        properties.setProperty(HALF, Integer.toString(half));
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                properties.store(writer, "Blocks from the center of this world to each side of its planet");
            }
        } catch (IOException error) {
            BoundlessHeights.LOGGER.error("Cannot write {}", file, error);
        }
    }
}
