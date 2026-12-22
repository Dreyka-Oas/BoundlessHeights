package oas.dreyka.boundlesscosmos;

import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlesscosmos.cube.LevelCubes;
import oas.dreyka.boundlesscosmos.server.ServerCubes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Names shared by the whole mod, and the choice of the cube handler of each world. */
public final class BoundlessCosmos {
    public static final String MOD_ID = "boundlesscosmos";
    public static final Logger LOGGER = LoggerFactory.getLogger("BoundlessCosmos");

    /** Set by the client entry point, so that no client class is named in shared code. */
    private static Function<Level, LevelCubes> clientCubes = LevelCubes::new;

    private BoundlessCosmos() {
    }

    public static void setClientCubes(Function<Level, LevelCubes> factory) {
        clientCubes = factory;
    }

    public static LevelCubes createCubes(Level level) {
        return level instanceof ServerLevel server ? new ServerCubes(server) : clientCubes.apply(level);
    }
}
