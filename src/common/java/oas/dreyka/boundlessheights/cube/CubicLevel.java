package oas.dreyka.boundlessheights.cube;

import net.minecraft.world.level.Level;

/** Added to every {@link Level}: the way to its cubes. */
public interface CubicLevel {
    LevelCubes boundlessheights$cubes();

    static LevelCubes of(Level level) {
        return ((CubicLevel) level).boundlessheights$cubes();
    }
}
