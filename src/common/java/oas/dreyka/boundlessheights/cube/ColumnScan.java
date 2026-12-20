package oas.dreyka.boundlessheights.cube;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.Shapes;
import oas.dreyka.boundlessheights.compat.Game;

/** Looks down a column of blocks, cubes included, jumping over the empty stretches between them. */
public final class ColumnScan {
    private static final int NOTHING = Integer.MIN_VALUE;

    private ColumnScan() {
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
    private static int skyEdgeBelow(CubeColumn column, int x, int z, int fromY) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState top = column.knownState(x, fromY, z);
        int y = fromY;
        while (y > -WidePos.LIMIT) {
            if ((y & 15) == 0) {
                int sectionY = SectionPos.blockToSectionCoord(y - 1);
                LevelChunkSection section = column.known(sectionY);
                if (section == null && !column.stateOfMissing(sectionY).isAir()) {
                    return y;
                }
                if (section == null || section.hasOnlyAir()) {
                    if (stopsSky(top, air)) {
                        return y;
                    }
                    int next = section == null ? column.nextSectionBelow(sectionY, NOTHING) : sectionY - 1;
                    if (next == NOTHING) {
                        return NOTHING;
                    }
                    y = SectionPos.sectionToBlockCoord(next + 1);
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
        return NOTHING;
    }

    /** Keeps the sky map right after the block at x, y, z changed. Returns true when the map changed. */
    public static boolean updateSky(CubeColumn column, int x, int y, int z) {
        int[] sky = column.sky();
        int index = x + z * 16;
        int edge = sky[index];
        if (y + 1 < edge) {
            return false;
        }
        BlockState middle = column.knownState(x, y, z);
        return updateSkyEdge(column, sky, index, y + 1, column.knownState(x, y + 1, z), middle)
            || updateSkyEdge(column, sky, index, y, middle, column.knownState(x, y - 1, z));
    }

    private static boolean updateSkyEdge(CubeColumn column, int[] sky, int index, int y, BlockState top, BlockState bottom) {
        int edge = sky[index];
        if (stopsSky(top, bottom)) {
            if (y > edge) {
                sky[index] = y;
                return true;
            }
        } else if (y == edge) {
            sky[index] = skyEdgeBelow(column, index & 15, index >> 4, y - 1);
            return true;
        }
        return false;
    }

    /** First free height above the highest matching block at or under {@code fromY}. */
    private static int heightBelow(CubeColumn column, int x, int z, int fromY, Predicate<BlockState> opaque) {
        int y = fromY;
        while (y > -WidePos.LIMIT) {
            int sectionY = SectionPos.blockToSectionCoord(y);
            LevelChunkSection section = column.known(sectionY);
            if (section == null && !column.stateOfMissing(sectionY).isAir()) {
                return y + 1;
            }
            if (section == null || section.hasOnlyAir()) {
                int next = section == null ? column.nextSectionBelow(sectionY, NOTHING) : sectionY - 1;
                if (next == NOTHING) {
                    break;
                }
                y = SectionPos.sectionToBlockCoord(next + 1) - 1;
                continue;
            }
            for (int bottom = SectionPos.sectionToBlockCoord(sectionY); y >= bottom; y--) {
                if (opaque.test(section.getBlockState(x, y & 15, z))) {
                    return y + 1;
                }
            }
        }
        return SectionPos.sectionToBlockCoord(column.world().minSection());
    }

    /** Highest block that matches at or under {@code fromY}; right under the normal range when there is none. */
    public static int highest(LevelChunk chunk, int x, int z, int fromY, Predicate<BlockState> wanted) {
        return heightBelow(CubeColumn.of(chunk), x & 15, z & 15, fromY, wanted) - 1;
    }

    /** Height map rule of the game, for any height. Returns true when the map changed. */
    public static boolean updateHeight(CubeColumn column, WideHeightmap map, int x, int y, int z, BlockState state) {
        int[] heights = map.boundlessheights$wide();
        int index = x + z * 16;
        int first = heights[index];
        if (y <= first - 2) {
            return false;
        }
        if (map.boundlessheights$isOpaque(state)) {
            if (y < first) {
                return false;
            }
            heights[index] = y + 1;
            return true;
        }
        if (y != first - 1) {
            return false;
        }
        heights[index] = heightBelow(column, x, z, y - 1, map::boundlessheights$isOpaque);
        return true;
    }

    /** Takes a cube that just appeared into account. Returns the columns (x + z * 16) whose sky changed. */
    public static IntList include(CubeColumn column, Cube cube) {
        IntList changed = new IntArrayList();
        int bottom = SectionPos.sectionToBlockCoord(cube.y());
        int top = bottom + 16;
        int[] sky = column.sky();
        for (int index = 0; index < 256; index++) {
            if (sky[index] <= top) {
                int edge = skyEdgeWith(column, cube, index, sky[index]);
                if (edge != sky[index]) {
                    sky[index] = edge;
                    changed.add(index);
                }
            }
        }
        LevelCubes world = column.world();
        // A planet under the normal heights, with nothing above it, is the highest thing there.
        int nothing = cube.y() < world.minSection() && !world.ground().isDeep(ChunkPlace.x(column.chunk().getPos()), cube.y(), ChunkPlace.z(column.chunk().getPos()))
            && world.ground().hasPlanets(ChunkPlace.x(column.chunk().getPos()), ChunkPlace.z(column.chunk().getPos()))
            ? SectionPos.sectionToBlockCoord(world.minSection()) : NOTHING;
        if ((cube.y() > world.maxSection() || nothing != NOTHING) && !cube.section().hasOnlyAir()) {
            for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
                raiseHeights((WideHeightmap) entry.getValue(), cube, bottom, top, nothing);
            }
        }
        return changed;
    }

    private static int skyEdgeWith(CubeColumn column, Cube cube, int index, int edge) {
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
        return edge == top ? skyEdgeBelow(column, x, z, bottom) : edge;
    }

    /** @param nothing height that stands for a column without any block */
    private static void raiseHeights(WideHeightmap map, Cube cube, int bottom, int top, int nothing) {
        int[] heights = map.boundlessheights$wide();
        for (int index = 0; index < 256; index++) {
            for (int y = top - 1; y >= bottom && (y >= heights[index] || heights[index] == nothing); y--) {
                if (map.boundlessheights$isOpaque(cube.section().getBlockState(index & 15, y & 15, index >> 4))) {
                    heights[index] = y + 1;
                    break;
                }
            }
        }
    }
}
