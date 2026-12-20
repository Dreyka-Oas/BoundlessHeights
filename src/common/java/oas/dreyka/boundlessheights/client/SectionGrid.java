package oas.dreyka.boundlessheights.client;

import oas.dreyka.boundlessheights.config.Settings;

/**
 * The grid of drawn sections follows the camera on Y as the game makes it follow on X and Z, so its size depends on the
 * view distance and never on the height of the world.
 */
public final class SectionGrid {
    private SectionGrid() {
    }

    /** Sections drawn above the camera, and as many below. */
    public static int reach(int viewDistance) {
        return Math.min(viewDistance, Settings.HIGHEST_VIEW);
    }

    /** Layer of the grid holding a section: the same one whatever the height of the camera. */
    public static int layerOf(int sectionY, int layers) {
        return Math.floorMod(sectionY, layers);
    }

    /** Height of the section held by one layer when the camera is at the given section height. */
    public static int heightOf(int layer, int cameraY, int layers) {
        int lowest = cameraY - layers / 2;
        return lowest + Math.floorMod(layer - lowest, layers);
    }
}
