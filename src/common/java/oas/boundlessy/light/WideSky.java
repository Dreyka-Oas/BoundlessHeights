package oas.boundlessy.light;

import oas.boundlessy.cube.CubeColumn;

/** Added to the sky map of a chunk: from then on it answers with the heights kept by the cubes. Null = back to normal. */
public interface WideSky {
    void boundlessy$follow(CubeColumn column);
}
