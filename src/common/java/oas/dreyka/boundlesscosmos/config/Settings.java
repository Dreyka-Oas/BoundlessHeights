package oas.dreyka.boundlesscosmos.config;

import oas.dreyka.boundlesscosmos.api.Planets;
import oas.dreyka.boundlesscosmos.planet.HomePlanet;
import oas.dreyka.boundlesscosmos.planet.sky.SkyPlan;
import oas.dreyka.oascore.api.OasConfig;
import oas.dreyka.oascore.api.OasOptions;
import oas.dreyka.oascore.api.OptionGroup;
import oas.dreyka.oascore.api.option.BoolOption;
import oas.dreyka.oascore.api.option.IntOption;

/** Every setting of the mod, kept and shown by OasCore. Only a server reads them: players are told the result. */
public final class Settings {
    private static final OasOptions OPTIONS = OasConfig.define("boundlesscosmos");
    /** A planet narrower than this has no room for the place where players appear. */
    private static final int NARROWEST_HOME = 1024;

    private static final OptionGroup WORLD = OPTIONS.rules("world");
    private static final IntOption HOME_WIDTH = WORLD.integer("homeWidth", 100_000, 0, 2_000_000_000);
    private static final BoolOption GENERATE_BELOW = WORLD.bool("generateBelow", true);
    private static final BoolOption OPEN_BEDROCK = WORLD.bool("openBedrock", true);
    private static final BoolOption DEEP_CAVES = WORLD.bool("deepCaves", true);
    private static final IntOption CAVE_SIZE = WORLD.integer("caveSize", 100, 10, 300);
    private static final BoolOption DEEP_LAVA = WORLD.bool("deepLava", true);
    private static final BoolOption DEEP_ORES = WORLD.bool("deepOres", true);
    private static final IntOption ORE_AMOUNT = WORLD.integer("oreAmount", 100, 10, 1000);

    private static final OptionGroup PLANETS = OPTIONS.rules("planets");
    private static final BoolOption EARTH = PLANETS.bool("earth", true);
    private static final IntOption SPACE_GRAVITY = PLANETS.integer("spaceGravity", SkyPlan.DEFAULT.spaceGravity(), 0, BallOptions.STRONGEST_PULL);
    private static final BallOptions SUN = BallOptions.of(PLANETS, "sun", SkyPlan.DEFAULT.sun());
    private static final BoolOption SUN_BURNS = PLANETS.bool("sunBurns", true);
    private static final BallOptions MOON = BallOptions.of(PLANETS, "moon", SkyPlan.DEFAULT.moon());

    private static final OptionGroup WEATHER = OPTIONS.rules("weather");
    private static final IntOption WEATHER_TOP = WEATHER.integer("weatherTop", SkyPlan.CLOUD_HEIGHT, -AirSettings.HIGHEST_TOP, AirSettings.HIGHEST_TOP);

    private static final AirSettings AIR = new AirSettings(OPTIONS.rules("air"));

    /** What the picture of the game can hold above and below the eyes. */
    public static final int HIGHEST_VIEW = 24;
    public static final int WIDEST_VIEW = 32;
    private static final int TICKS_PER_SECOND = 20;
    private static final OptionGroup DISTANCES = OPTIONS.rules("distances");
    private static final BoolOption SAME_HEIGHT = DISTANCES.bool("sameHeight", false);
    private static final IntOption VIEW_WIDTH = DISTANCES.integer("viewWidth", 0, 0, WIDEST_VIEW);
    private static final IntOption VIEW_HEIGHT = DISTANCES.integer("viewHeight", 8, 2, HIGHEST_VIEW);
    private static final IntOption SIMULATION_WIDTH = DISTANCES.integer("simulationWidth", 0, 0, WIDEST_VIEW);
    private static final IntOption SIMULATION_HEIGHT = DISTANCES.integer("simulationHeight", 8, 2, HIGHEST_VIEW);

    private static final OptionGroup LOADING = OPTIONS.rules("loading");
    private static final IntOption CUBES_PER_TICK = LOADING.integer("cubesPerTick", 48, 1, 512);
    private static final IntOption KEEP_SECONDS = LOADING.integer("keepSeconds", 10, 1, 600);

    private Settings() {
    }

    /** Called by the entry point of each loader. */
    public static void register() {
        OasConfig.register(OPTIONS);
    }

    /** Blocks from the center to each side of the planet new worlds are, as {@link HomePlanet} counts them. */
    public static int homeHalf() {
        if (!EARTH.get() || !Planets.hasEarth()) {
            return HomePlanet.NOWHERE;
        }
        int width = HOME_WIDTH.get();
        return width == 0 ? 0 : Math.max(NARROWEST_HOME, width) / 2;
    }

    /** Read once, when a world opens. */
    public static SkyPlan sky() {
        return new SkyPlan(SUN.read(), MOON.read(), SPACE_GRAVITY.get(), WEATHER_TOP.get());
    }

    public static AirSettings air() {
        return AIR;
    }

    public static boolean sunBurns() {
        return SUN_BURNS.get();
    }

    /** Is there ground under the normal bottom of the world? */
    public static boolean generateBelow() {
        return GENERATE_BELOW.get();
    }

    public static boolean openBedrock() {
        return OPEN_BEDROCK.get();
    }

    public static boolean deepCaves() {
        return DEEP_CAVES.get();
    }

    public static boolean deepOres() {
        return DEEP_ORES.get();
    }

    /** 1 = as designed. */
    public static double caveSize() {
        return SkyPlan.fraction(CAVE_SIZE.get());
    }

    public static boolean deepLava() {
        return DEEP_LAVA.get();
    }

    /** 1 = as designed. */
    public static double oreAmount() {
        return SkyPlan.fraction(ORE_AMOUNT.get());
    }

    /** How long a cube nobody is near stays loaded. */
    public static int keepTicks() {
        return KEEP_SECONDS.get() * TICKS_PER_SECOND;
    }

    /** Chunks shown around each player, or 0 to leave the choice to the game. */
    public static int viewWidth() {
        return atLeast(2, VIEW_WIDTH.get());
    }

    /** Chunks that live around each player, or 0 to leave the choice to the game, which accepts no less than five. */
    public static int simulationWidth() {
        return atLeast(5, SIMULATION_WIDTH.get());
    }

    private static int atLeast(int least, int width) {
        return width == 0 ? 0 : Math.max(least, width);
    }

    /** Cubes shown above and below a player who sees that many chunks around. */
    public static int viewHeight(int width) {
        return SAME_HEIGHT.get() ? Math.min(width, HIGHEST_VIEW) : VIEW_HEIGHT.get();
    }

    /** Cubes that live above and below a player around whom that many chunks live. */
    public static int simulationHeight(int width) {
        return SAME_HEIGHT.get() ? Math.min(width, HIGHEST_VIEW) : SIMULATION_HEIGHT.get();
    }

    /** How many cubes each player may receive per tick. */
    public static int cubesPerTick() {
        return CUBES_PER_TICK.get();
    }
}
