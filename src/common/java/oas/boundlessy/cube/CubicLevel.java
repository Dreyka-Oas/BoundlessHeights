package oas.boundlessy.cube;

import net.minecraft.world.level.Level;

/** Added to every {@link Level}: the way to its cubes. */
public interface CubicLevel {
    LevelCubes boundlessy$cubes();

    static LevelCubes of(Level level) {
        return ((CubicLevel) level).boundlessy$cubes();
    }
}
