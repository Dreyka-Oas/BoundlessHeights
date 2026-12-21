package oas.dreyka.boundlessheights.cube;

import java.util.Collection;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.cube.scan.WideHeightmap;
import oas.dreyka.boundlessheights.light.sky.WideSky;
import oas.dreyka.boundlessheights.planet.WorldGround;

/** The cubes stacked above and below the normal sections of one chunk. */
public final class CubeColumn {
    private final LevelChunk chunk;
    private final LevelCubes world;
    private final CubeMap cubes = new CubeMap();
    private volatile int[] sky;
    private final StoredCubes stored = new StoredCubes();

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
        cubes.put(cube);
    }

    public Cube remove(int sectionY) {
        return cubes.remove(sectionY);
    }

    /** Forgets everything, when the server sends the whole chunk again. */
    public void clear() {
        world.onCleared(this);
        cubes.clear();
        setSky(null);
        WideHeightmap.narrowAll(chunk);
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
        boolean cheap = !world.isOutside(sectionY) || cubes.contains(sectionY) || stored.contains(sectionY);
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
        return stored.highestBelow(sectionY, cubes.highestBelow(sectionY, best));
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
        int[] edges = WideSky.edgesOf(chunk.getSkyLightSources(), lowest);
        WideHeightmap.widenAll(chunk);
        setSky(edges);
    }

    /** Sections whose cube was changed by someone, so it is on disk or about to be. World thread only. */
    public StoredCubes stored() {
        return stored;
    }
}
