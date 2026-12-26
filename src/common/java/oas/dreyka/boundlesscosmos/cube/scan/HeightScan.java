package oas.dreyka.boundlesscosmos.cube.scan;

import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import oas.dreyka.boundlesscosmos.cube.Cube;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import oas.dreyka.boundlesscosmos.cube.pos.ChunkPlace;
import oas.dreyka.boundlesscosmos.cube.pos.WidePos;
import oas.dreyka.boundlesscosmos.planet.WorldGround;

/** Keeps the height maps of the game right for a column of blocks, cubes included. */
public final class HeightScan {
    private HeightScan() {
    }

    /** First free height above the highest matching block at or under {@code fromY}. */
    private static int heightBelow(CubeColumn column, int index, int fromY, Predicate<BlockState> opaque) {
        int y = fromY;
        while (y > -WidePos.LIMIT) {
            int sectionY = SectionPos.blockToSectionCoord(y);
            LevelChunkSection section = column.known(sectionY);
            if (ColumnScan.isUnvisitedRock(column, sectionY, section)) {
                return y + 1;
            }
            if (ColumnScan.isEmpty(section)) {
                int top = ColumnScan.topOfNext(column, sectionY, section);
                if (top == ColumnScan.NOTHING) {
                    break;
                }
                y = top - 1;
                continue;
            }
            for (int bottom = SectionPos.sectionToBlockCoord(sectionY); y >= bottom; y--) {
                if (opaque.test(section.getBlockState(index & 15, y & 15, index >> 4))) {
                    return y + 1;
                }
            }
        }
        return SectionPos.sectionToBlockCoord(column.world().minSection());
    }

    /** Highest block that matches at or under {@code from}; right under the normal range when there is none. */
    public static int highest(LevelChunk chunk, BlockPos from, Predicate<BlockState> wanted) {
        return heightBelow(CubeColumn.of(chunk), (from.getX() & 15) + (from.getZ() & 15) * 16, from.getY(), wanted) - 1;
    }

    /**
     * Height map rule of the game, for any height. Returns true when the map changed.
     *
     * @param index place of the column in the map: x, then z
     */
    public static boolean update(WideHeightmap map, int index, int y, BlockState state) {
        int[] heights = map.boundlesscosmos$wide();
        int first = heights[index];
        if (y <= first - 2) {
            return false;
        }
        if (map.boundlesscosmos$isOpaque(state)) {
            if (y < first) {
                return false;
            }
            heights[index] = y + 1;
            return true;
        }
        if (y != first - 1) {
            return false;
        }
        heights[index] = heightBelow(map.boundlesscosmos$column(), index, y - 1, map::boundlesscosmos$isOpaque);
        return true;
    }

    /** Takes a cube that just appeared into account. */
    public static void include(CubeColumn column, Cube cube) {
        if (cube.section().hasOnlyAir()) {
            return;
        }
        int nothing = isTopPlanet(column, cube) ? SectionPos.sectionToBlockCoord(column.world().minSection()) : ColumnScan.NOTHING;
        if (cube.y() <= column.world().maxSection() && nothing == ColumnScan.NOTHING) {
            return;
        }
        for (Map.Entry<Heightmap.Types, Heightmap> entry : column.chunk().getHeightmaps()) {
            raise((WideHeightmap) entry.getValue(), cube, nothing);
        }
    }

    /** A planet under the normal heights, with nothing above it, is the highest thing there. */
    private static boolean isTopPlanet(CubeColumn column, Cube cube) {
        WorldGround ground = column.world().ground();
        ChunkPos pos = column.chunk().getPos();
        int x = ChunkPlace.x(pos);
        int z = ChunkPlace.z(pos);
        return cube.y() < column.world().minSection() && !ground.isDeep(x, cube.y(), z) && ground.hasPlanets(x, z);
    }

    /** @param nothing height that stands for a column without any block */
    private static void raise(WideHeightmap map, Cube cube, int nothing) {
        int[] heights = map.boundlesscosmos$wide();
        int bottom = SectionPos.sectionToBlockCoord(cube.y());
        for (int index = 0; index < heights.length; index++) {
            for (int y = bottom + 15; y >= bottom && (y >= heights[index] || heights[index] == nothing); y--) {
                if (map.boundlesscosmos$isOpaque(cube.section().getBlockState(index & 15, y & 15, index >> 4))) {
                    heights[index] = y + 1;
                    break;
                }
            }
        }
    }
}
