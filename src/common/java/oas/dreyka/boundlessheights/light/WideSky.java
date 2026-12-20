package oas.dreyka.boundlessheights.light;

import oas.dreyka.boundlessheights.cube.CubeColumn;

/** Added to the sky map of a chunk: from then on it answers with the heights kept by the cubes. Null = back to normal. */
public interface WideSky {
    void boundlessheights$follow(CubeColumn column);
}
