package oas.dreyka.boundlessheights.config;

/** Current value of every setting. */
public final class Settings {
    private static volatile boolean generateBelow = true;
    private static volatile boolean openBedrock = true;
    private static volatile boolean deepCaves = true;
    private static volatile boolean deepOres = true;
    private static volatile int verticalDistance = 8;
    private static volatile int cubesPerTick = 48;

    private Settings() {
    }

    public static boolean generateBelow() {
        return generateBelow;
    }

    public static boolean openBedrock() {
        return openBedrock;
    }

    public static boolean deepCaves() {
        return deepCaves;
    }

    public static boolean deepOres() {
        return deepOres;
    }

    /** How many cubes are kept around each player, up and down. */
    public static int verticalDistance() {
        return verticalDistance;
    }

    /** How many cubes each player may receive per tick. */
    public static int cubesPerTick() {
        return cubesPerTick;
    }
}
