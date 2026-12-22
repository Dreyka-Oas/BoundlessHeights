package oas.dreyka.boundlesscosmos.cube;

import net.minecraft.world.level.Level;

/** Added to every {@link Level}: the way to its cubes. */
public interface CubicLevel {
    LevelCubes boundlesscosmos$cubes();

    static LevelCubes of(Level level) {
        return ((CubicLevel) level).boundlesscosmos$cubes();
    }
}
