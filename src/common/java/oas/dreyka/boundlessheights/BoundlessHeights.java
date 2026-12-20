package oas.dreyka.boundlessheights;

import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import oas.dreyka.boundlessheights.server.ServerCubes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Names shared by the whole mod, and the choice of the cube handler of each world. */
public final class BoundlessHeights {
    public static final String MOD_ID = "boundlessheights";
    public static final Logger LOGGER = LoggerFactory.getLogger("BoundlessHeights");

    /** Set by the client entry point, so that no client class is named in shared code. */
    private static Function<Level, LevelCubes> clientCubes = LevelCubes::new;

    private BoundlessHeights() {
    }

    public static void setClientCubes(Function<Level, LevelCubes> factory) {
        clientCubes = factory;
    }

    public static LevelCubes createCubes(Level level) {
        return level instanceof ServerLevel server ? new ServerCubes(server) : clientCubes.apply(level);
    }
}
