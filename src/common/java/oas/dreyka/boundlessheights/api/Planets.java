package oas.dreyka.boundlessheights.api;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import oas.dreyka.boundlessheights.cube.CubicLevel;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import oas.dreyka.boundlessheights.planet.sky.Moon;
import oas.dreyka.boundlessheights.planet.sky.SkyPlan;
import oas.dreyka.boundlessheights.planet.sky.Sun;

/**
 * Where other mods add their planets.
 *
 * <p>Do it while your mod starts, in the code shared by the server and the players: both need the same planets.
 */
public final class Planets {
    /** The planet a new world is. It has no {@link Planet}: the game makes it. */
    public static final String EARTH = "boundlessheights:earth";
    public static final String SUN = "boundlessheights:sun";
    public static final String MOON = "boundlessheights:moon";

    private record Sky(Planet[] planets, Surroundings space) {
        private static final Sky EMPTY = new Sky(new Planet[0], Surroundings.EMPTY_SPACE);
    }

    private static final Map<ResourceKey<Level>, Sky> SKIES = new ConcurrentHashMap<>();
    private static volatile boolean hasEarth = true;

    static {
        register(new Sun(SkyPlan.DEFAULT.sun()));
        register(new Moon(SkyPlan.DEFAULT.moon()));
    }

    private Planets() {
    }

    /** Adds a planet. Where two of them overlap, the first one added wins. */
    public static synchronized void register(Planet planet) {
        PlanetBox box = planet.box();
        Objects.requireNonNull(planet.ground(), "ground");
        if (!isInReach(box)) {
            throw new IllegalArgumentException("Planet " + planet.id() + " goes past " + WidePos.LIMIT + " blocks");
        }
        Sky sky = sky(planet.dimension());
        for (Planet other : sky.planets) {
            if (other.id().equals(planet.id())) {
                throw new IllegalArgumentException("Planet " + planet.id() + " is already there");
            }
        }
        Planet[] planets = Arrays.copyOf(sky.planets, sky.planets.length + 1);
        planets[sky.planets.length] = planet;
        SKIES.put(planet.dimension(), new Sky(planets, sky.space));
    }

    /**
     * Takes a planet away, {@link #SUN}, {@link #MOON} and {@link #EARTH} included. Without the earth, new worlds start
     * as empty space; those that already have it keep it. Do it while your mod starts, as for {@link #register}.
     *
     * @return false when there is no such planet
     */
    public static synchronized boolean remove(String id) {
        if (id.equals(EARTH)) {
            boolean had = hasEarth;
            hasEarth = false;
            return had;
        }
        for (Map.Entry<ResourceKey<Level>, Sky> entry : SKIES.entrySet()) {
            Sky sky = entry.getValue();
            Planet[] left = Arrays.stream(sky.planets).filter(planet -> !planet.id().equals(id)).toArray(Planet[]::new);
            if (left.length < sky.planets.length) {
                entry.setValue(new Sky(left, sky.space));
                return true;
            }
        }
        return false;
    }

    /** Do new worlds start on a planet made by the game? */
    public static boolean hasEarth() {
        return hasEarth;
    }

    /** Changes what it is like between the planets of a world. */
    public static synchronized void setSpace(ResourceKey<Level> dimension, Surroundings space) {
        SKIES.put(dimension, new Sky(sky(dimension).planets, Objects.requireNonNull(space)));
    }

    /** Planets of a world, in the order they were added. */
    public static List<Planet> in(ResourceKey<Level> dimension) {
        return List.of(sky(dimension).planets);
    }

    public static Surroundings space(ResourceKey<Level> dimension) {
        return sky(dimension).space;
    }

    /** What applies at a block: a {@link Planet}, the space, or null on the planet the world itself is. */
    public static Surroundings at(Level level, int x, int y, int z) {
        return CubicLevel.of(level).ground().at(x, y, z);
    }

    private static Sky sky(ResourceKey<Level> dimension) {
        return SKIES.getOrDefault(dimension, Sky.EMPTY);
    }

    private static boolean isInReach(PlanetBox box) {
        return Math.min(Math.min(box.minX(), box.minY()), box.minZ()) > -WidePos.LIMIT
            && Math.max(Math.max(box.maxX(), box.maxY()), box.maxZ()) < WidePos.LIMIT;
    }
}
