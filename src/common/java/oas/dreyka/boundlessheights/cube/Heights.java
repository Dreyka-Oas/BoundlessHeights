package oas.dreyka.boundlessheights.cube;

/** Answers given to the game's own code when it asks how low or high a block may be. */
public final class Heights {
    private Heights() {
    }

    public static int lowest(int normal) {
        return WidePos.isVanillaWire() ? normal : -WidePos.LIMIT;
    }

    public static int highest(int normal) {
        return WidePos.isVanillaWire() ? normal : WidePos.LIMIT;
    }

    /** For code that searches block by block: far enough to find something, never a million steps. */
    public static int lowestNear(int normal, int y) {
        return WidePos.isVanillaWire() ? normal : Math.min(normal, y - 128);
    }

    public static int highestNear(int normal, int y) {
        return WidePos.isVanillaWire() ? normal : Math.max(normal, y + 128);
    }
}
