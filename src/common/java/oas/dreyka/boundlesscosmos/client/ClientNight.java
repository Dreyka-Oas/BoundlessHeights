package oas.dreyka.boundlesscosmos.client;

/** Whether the server last said that the player is where there is no air. */
public final class ClientNight {
    private static volatile boolean night;

    private ClientNight() {
    }

    static void set(boolean now) {
        night = now;
    }

    public static boolean is() {
        return night;
    }
}
