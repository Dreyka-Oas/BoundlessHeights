package oas.dreyka.boundlessheights.cube;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.Collection;
import java.util.Map;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import oas.dreyka.boundlessheights.light.WideSky;
import oas.dreyka.boundlessheights.planet.WorldGround;

/**
 * The cubes stacked above and below the normal sections of one chunk.
 *
 * <p>The cube map is replaced, never edited, because the light thread and the path finder read it while the world
 * thread loads and unloads cubes.
 */
public final class CubeColumn {
    private static final Int2ObjectOpenHashMap<Cube> NONE = new Int2ObjectOpenHashMap<>();

    private final LevelChunk chunk;
    private final LevelCubes world;
    private volatile Int2ObjectOpenHashMap<Cube> cubes = NONE;
    private volatile int[] sky;
    private final IntOpenHashSet stored = new IntOpenHashSet();
    private boolean listed;

    public CubeColumn(LevelChunk chunk, LevelCubes world) {
        this.chunk = chunk;
        this.world = world;
    }

    public static CubeColumn of(LevelChunk chunk) {
        return ((CubicChunk) chunk).boundlessheights$column();
    }

    public LevelChunk chunk() {
        return chunk;
    }

    public LevelCubes world() {
        return world;
    }

    public Cube peek(int sectionY) {
        return cubes.get(sectionY);
    }

    public Collection<Cube> cubes() {
        return cubes.values();
    }

    public boolean isEmpty() {
        return cubes.isEmpty();
    }

    public void put(Cube cube) {
        widen();
        Int2ObjectOpenHashMap<Cube> next = cubes.clone();
        next.put(cube.y(), cube);
        cubes = next;
    }

    public Cube remove(int sectionY) {
        if (!cubes.containsKey(sectionY)) {
            return null;
        }
        Int2ObjectOpenHashMap<Cube> next = cubes.clone();
        Cube removed = next.remove(sectionY);
        cubes = next;
        return removed;
    }

    /** Forgets everything, when the server sends the whole chunk again. */
    public void clear() {
        world.onCleared(this);
        cubes = NONE;
        setSky(null);
        for (Map.Entry<Heightmap.Types, Heightmap> entry : chunk.getHeightmaps()) {
            ((WideHeightmap) entry.getValue()).boundlessheights$setWide(null);
        }
    }

    /** Blocks of any section, normal or not; null = nothing but air, or the unloaded floor. */
    public LevelChunkSection section(int sectionY) {
        if (!world.isOutside(sectionY)) {
            return chunk.getSections()[sectionY - world.minSection()];
        }
        Cube cube = cubes.get(sectionY);
        if (cube != null) {
            return cube.section();
        }
        return world.isOwnThread() ? world.load(this, sectionY) : null;
    }

    public LevelChunkSection sectionForWrite(int sectionY) {
        LevelChunkSection section = section(sectionY);
        return section != null ? section : world.create(this, sectionY).section();
    }

    /** What stands for a whole section that is not loaded: the rock of a planet, or air. */
    public BlockState stateOfMissing(int sectionY) {
        return world.ground().missing(ChunkPlace.x(chunk.getPos()), sectionY, ChunkPlace.z(chunk.getPos()));
    }

    public BlockState state(int x, int y, int z) {
        int sectionY = SectionPos.blockToSectionCoord(y);
        LevelChunkSection section = section(sectionY);
        return section == null ? stateOfMissing(sectionY) : section.getBlockState(x & 15, y & 15, z & 15);
    }

    public FluidState fluid(int x, int y, int z) {
        LevelChunkSection section = section(SectionPos.blockToSectionCoord(y));
        return section == null ? Fluids.EMPTY.defaultFluidState() : section.getFluidState(x & 15, y & 15, z & 15);
    }

    /** Like {@link #section}, but ground nobody visited yet is taken for solid rock instead of being made. */
    public LevelChunkSection known(int sectionY) {
        boolean cheap = !world.isOutside(sectionY) || cubes.containsKey(sectionY) || stored.contains(sectionY);
        return cheap ? section(sectionY) : null;
    }

    public BlockState knownState(int x, int y, int z) {
        int sectionY = SectionPos.blockToSectionCoord(y);
        LevelChunkSection section = known(sectionY);
        return section == null ? stateOfMissing(sectionY) : section.getBlockState(x & 15, y & 15, z & 15);
    }

    /** Highest section under this one that may hold blocks, or the given fallback when there is none. */
    public int nextSectionBelow(int sectionY, int fallback) {
        int best = Math.max(fallback, world.ground().nextBelow(ChunkPlace.x(chunk.getPos()), sectionY, ChunkPlace.z(chunk.getPos())));
        if (sectionY > world.maxSection()) {
            best = Math.max(best, world.maxSection());
        }
        for (Int2ObjectMap.Entry<Cube> entry : cubes.int2ObjectEntrySet()) {
            int y = entry.getIntKey();
            if (y < sectionY && y > best) {
                best = y;
            }
        }
        var iterator = stored.iterator();
        while (iterator.hasNext()) {
            int y = iterator.nextInt();
            if (y < sectionY && y > best) {
                best = y;
            }
        }
        return best;
    }

    /** Lowest block reached by the open sky for each of the 256 columns, or null while the game's own map is enough. */
    public int[] sky() {
        return sky;
    }

    /** The game's own sky map answers with these heights from now on. */
    public void setSky(int[] edges) {
        sky = edges;
        ((WideSky) chunk.getSkyLightSources()).boundlessheights$follow(edges == null ? null : this);
    }

    /** Copies the game's maps into wide ones, the first time this chunk gets a cube. */
    public void widen() {
        if (sky != null) {
            return;
        }
        int rock = world.ground().nextBelow(ChunkPlace.x(chunk.getPos()), Integer.MAX_VALUE, ChunkPlace.z(chunk.getPos()));
        int lowest = rock == WorldGround.NOTHING ? Integer.MIN_VALUE : SectionPos.sectionToBlockCoord(rock + 1);
        int[] edges = new int[256];
        for (int i = 0; i < 256; i++) {
            edges[i] = Math.max(lowest, chunk.getSkyLightSources().getLowestSourceY(i & 15, i >> 4));
        }
        for (Map.Entry<Heightmap.Types, Heightmap> entry : chunk.getHeightmaps()) {
            int[] heights = new int[256];
            for (int i = 0; i < 256; i++) {
                heights[i] = entry.getValue().getFirstAvailable(i & 15, i >> 4);
            }
            ((WideHeightmap) entry.getValue()).boundlessheights$setWide(heights);
        }
        setSky(edges);
    }

    /** Sections whose cube was changed by someone, so it is on disk or about to be. World thread only. */
    public IntSet stored() {
        return stored;
    }

    /** The lowest of the stored cubes and of the given height. */
    public int lowestStored(int sectionY) {
        int lowest = sectionY;
        for (int y : stored) {
            lowest = Math.min(lowest, y);
        }
        return lowest;
    }

    public void addStored(int sectionY) {
        if (stored.add(sectionY)) {
            listed = false;
        }
    }

    /** Nothing readable is left of that cube. */
    public void forgetStored(int sectionY) {
        if (stored.remove(sectionY)) {
            listed = false;
        }
    }

    /** True while the list of cubes on disk, apart from the chunk file, is the same as {@link #stored}. */
    public boolean isListed() {
        return listed;
    }

    public void setListed() {
        listed = true;
    }
}
