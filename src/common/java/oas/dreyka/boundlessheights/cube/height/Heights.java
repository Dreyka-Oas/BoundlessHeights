package oas.dreyka.boundlessheights.cube.height;

import oas.dreyka.boundlessheights.cube.pos.WidePos;

/** Answers given to the game's own code when it asks how low or high a block may be. */
public final class Heights {
    public static final int FAR = 512;
    private static final int SEARCH_STEP = 128;

    private Heights() {
    }

    public static int lowest(int normal) {
        return WidePos.isVanillaWire() ? normal : -WidePos.LIMIT;
    }

    public static int highest(int normal) {
        return WidePos.isVanillaWire() ? normal : WidePos.LIMIT;
    }

    /**
     * For code that searches block by block: far enough to find something, never a million steps. Around the normal range it
     * still goes to the normal end.
     */
    public static int lowestNear(int normal, int y) {
        return WidePos.isVanillaWire() || y - SEARCH_STEP > normal && y - normal < FAR ? normal : y - SEARCH_STEP;
    }

    public static int highestNear(int normal, int y) {
        return WidePos.isVanillaWire() || y + SEARCH_STEP < normal && normal - y < FAR ? normal : y + SEARCH_STEP;
    }
}
