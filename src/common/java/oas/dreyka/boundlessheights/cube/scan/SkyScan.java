package oas.dreyka.boundlessheights.cube.scan;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.shapes.Shapes;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.pos.WidePos;

/** Finds how far down the open sky reaches in a column of blocks, cubes included. */
public final class SkyScan {
    private SkyScan() {
    }

    /** Same rule as the game's sky light: does light coming straight down stop between these two blocks? */
    private static boolean stopsSky(BlockState top, BlockState bottom) {
        if (Game.lightDampening(bottom) != 0) {
            return true;
        }
        return Shapes.faceShapeOccludes(
            Game.occlusionShape(top, Direction.DOWN), Game.occlusionShape(bottom, Direction.UP));
    }

    /** Lowest block lit by the open sky, knowing that the sky reaches {@code fromY}; MIN_VALUE = down to the void. */
    private static int edgeBelow(CubeColumn column, int x, int z, int fromY) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState top = column.knownState(x, fromY, z);
        int y = fromY;
        while (y > -WidePos.LIMIT) {
            if ((y & 15) == 0) {
                int sectionY = SectionPos.blockToSectionCoord(y - 1);
                LevelChunkSection section = column.known(sectionY);
                boolean isEmpty = ColumnScan.isEmpty(section);
                if (ColumnScan.isUnvisitedRock(column, sectionY, section) || isEmpty && stopsSky(top, air)) {
                    return y;
                }
                if (isEmpty) {
                    y = ColumnScan.topOfNext(column, sectionY, section);
                    top = air;
                    continue;
                }
            }
            BlockState bottom = column.knownState(x, y - 1, z);
            if (stopsSky(top, bottom)) {
                return y;
            }
            top = bottom;
            y--;
        }
        return ColumnScan.NOTHING;
    }

    /** Keeps the sky map right after the block at x, y, z changed. Returns true when the map changed. */
    public static boolean update(CubeColumn column, int x, int y, int z) {
        int[] sky = column.sky();
        int index = x + z * 16;
        int edge = sky[index];
        if (y + 1 < edge) {
            return false;
        }
        BlockState middle = column.knownState(x, y, z);
        int place = y + 1;
        boolean stops = stopsSky(column.knownState(x, place, z), middle);
        if (!movesEdge(place, edge, stops)) {
            place = y;
            stops = stopsSky(middle, column.knownState(x, y - 1, z));
            if (!movesEdge(place, edge, stops)) {
                return false;
            }
        }
        sky[index] = stops ? place : edgeBelow(column, x, z, place - 1);
        return true;
    }

    /** True when the sky edge must move to or from the gap above the block at this height. */
    private static boolean movesEdge(int place, int edge, boolean stops) {
        return stops ? place > edge : place == edge;
    }

    /** Takes a cube that just appeared into account. Returns the columns (x + z * 16) whose sky changed. */
    public static IntList include(CubeColumn column, Cube cube) {
        IntList changed = new IntArrayList();
        int top = SectionPos.sectionToBlockCoord(cube.y() + 1);
        int[] sky = column.sky();
        for (int index = 0; index < sky.length; index++) {
            if (sky[index] <= top) {
                int edge = edgeWith(column, cube, index, sky[index]);
                if (edge != sky[index]) {
                    sky[index] = edge;
                    changed.add(index);
                }
            }
        }
        return changed;
    }

    private static int edgeWith(CubeColumn column, Cube cube, int index, int edge) {
        int bottom = SectionPos.sectionToBlockCoord(cube.y());
        int top = bottom + 16;
        int x = index & 15;
        int z = index >> 4;
        if (!cube.section().hasOnlyAir()) {
            BlockState above = column.knownState(x, top, z);
            for (int y = top; y > bottom; y--) {
                BlockState below = cube.section().getBlockState(x, y - 1 & 15, z);
                if (stopsSky(above, below)) {
                    return edge == top ? y : Math.max(edge, y);
                }
                above = below;
            }
        }
        return edge == top ? edgeBelow(column, x, z, bottom) : edge;
    }
}
