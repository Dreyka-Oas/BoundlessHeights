package oas.dreyka.boundlessheights.compat;

/** Names the running game has with those of Mojang, before 1.21.4. */
public final class Names {
    /** Calls that ask for the lowest block of the world, whatever class they are made on. */
    public static final String MIN_Y = "getMinBuildHeight()I";
    /** Calls that ask for its top. */
    public static final String MAX_Y = "getMaxBuildHeight()I";

    private Names() {
    }
}
