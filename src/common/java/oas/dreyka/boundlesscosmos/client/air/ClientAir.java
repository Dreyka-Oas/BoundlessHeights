package oas.dreyka.boundlesscosmos.client.air;

import oas.dreyka.boundlesscosmos.net.message.AirMessage;

/** The air bar, as the server last told it. It goes away when the server stops talking about it. */
public final class ClientAir {
    public static final int WIDTH = 81;
    public static final int HEIGHT = 5;
    /** From the middle of the screen and from its bottom: above the food of the player. */
    public static final int RIGHT_OF_MIDDLE = 10;
    public static final int ABOVE_BOTTOM = 57;
    public static final int FRAME = 0xFF101820;
    public static final int FILL = 0xFF66D9FF;
    private static final long SHOWN_NANOS = 1_000_000_000L;

    private static AirMessage last;
    private static long heard;

    private ClientAir() {
    }

    public static void show(AirMessage message) {
        last = message;
        heard = System.nanoTime();
    }

    /** Pixels of the bar to fill, or -1 when there is no bar to draw. */
    public static int filled() {
        if (last == null || last.left() >= last.capacity() || System.nanoTime() - heard > SHOWN_NANOS) {
            return -1;
        }
        return WIDTH * last.left() / last.capacity();
    }
}
