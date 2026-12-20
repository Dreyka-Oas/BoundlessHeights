package oas.boundlessy;

import java.util.function.Function;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import oas.boundlessy.cube.LevelCubes;
import oas.boundlessy.server.ServerCubes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Names shared by the whole mod, and the choice of the cube handler of each world. */
public final class BoundlessY {
    public static final String MOD_ID = "boundlessy";
    public static final Logger LOGGER = LoggerFactory.getLogger("BoundlessY");

    /** Set by the client entry point, so that no client class is named in shared code. */
    private static Function<Level, LevelCubes> clientCubes = LevelCubes::new;

    private BoundlessY() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void setClientCubes(Function<Level, LevelCubes> factory) {
        clientCubes = factory;
    }

    public static LevelCubes createCubes(Level level) {
        return level instanceof ServerLevel server ? new ServerCubes(server) : clientCubes.apply(level);
    }
}
