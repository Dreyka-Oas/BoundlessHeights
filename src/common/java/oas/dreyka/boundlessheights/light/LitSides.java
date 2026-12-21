package oas.dreyka.boundlessheights.light;

import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.DataLayer;

/** Which of the six sections around one hold light that may come in through its side. */
public final class LitSides {
    private final boolean[] lit = new boolean[Direction.values().length];
    private boolean any;

    public LitSides(LightStorage levels, SectionPos pos) {
        for (Direction side : Direction.values()) {
            DataLayer layer = levels.boundlessheights$layer(SectionPos.offset(pos.asLong(), side));
            boolean isLit = layer != null && !layer.isEmpty();
            lit[side.ordinal()] = isLit;
            any |= isLit;
        }
    }

    public boolean any() {
        return any;
    }

    /** Is this block, counted from the corner of the section, against a lit side? */
    public boolean touches(int x, int y, int z) {
        return y == 0 && has(Direction.DOWN) || y == 15 && has(Direction.UP)
            || z == 0 && has(Direction.NORTH) || z == 15 && has(Direction.SOUTH)
            || x == 0 && has(Direction.WEST) || x == 15 && has(Direction.EAST);
    }

    private boolean has(Direction side) {
        return lit[side.ordinal()];
    }
}
