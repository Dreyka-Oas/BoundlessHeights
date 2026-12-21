package oas.dreyka.boundlessheights.planet;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import oas.dreyka.boundlessheights.api.Planet;
import oas.dreyka.boundlessheights.api.PlanetGround;
import oas.dreyka.boundlessheights.api.Surroundings;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import oas.dreyka.boundlessheights.planet.sky.SkyPlan;

/**
 * Where one world has ground, loaded or not: its own planet and those of other mods. The server and the players' games
 * answer alike, and any thread may ask.
 */
public final class WorldGround {
    public static final int NOTHING = PlanetGround.NOTHING;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final Level level;
    private final int minSection;
    private final ModPlanets others;
    private final Map<ResourceKey<Biome>, Optional<Holder<Biome>>> biomes = new ConcurrentHashMap<>();
    private volatile SkyPlan sky = SkyPlan.DEFAULT;
    private volatile HomePlanet home = new HomePlanet(null, 0);

    public WorldGround(Level level, int minSection) {
        this.level = level;
        this.minSection = minSection;
        this.others = new ModPlanets(level);
    }

    public HomePlanet home() {
        return home;
    }

    public void setHome(HomePlanet planet) {
        home = planet;
    }

    public SkyPlan sky() {
        return sky;
    }

    public void setSky(SkyPlan plan) {
        sky = plan;
        others.apply(plan);
    }

    // What a place is like

    /** Null where nothing differs from the normal game. */
    public Surroundings at(int x, int y, int z) {
        Planet planet = others.containing(x, y, z);
        if (planet != null) {
            return planet;
        }
        return home.hasBlock(x, y, z) ? null : others.space();
    }

    public boolean isSpace(int x, int y, int z) {
        return !home.isEndless() && at(x, y, z) == others.space();
    }

    /** Null to keep the biome the game made there. */
    public Holder<Biome> biome(int x, int y, int z) {
        Surroundings place = at(x, y, z);
        ResourceKey<Biome> key = place == null ? null : place.biome(x, y, z);
        return key == null ? null : biomes.computeIfAbsent(key, this::find).orElse(null);
    }

    private Optional<Holder<Biome>> find(ResourceKey<Biome> key) {
        return level.registryAccess().lookupOrThrow(Registries.BIOME).get(key).map(biome -> biome);
    }

    // Ground nobody visited yet

    /** Is this section under the normal range, inside the world's own planet? */
    public boolean isDeep(int x, int sectionY, int z) {
        HomePlanet planet = home;
        return planet.rock() != null && sectionY < minSection
            && sectionY >= SectionPos.blockToSectionCoord(planet.bottom()) && planet.hasChunk(x, z);
    }

    /** May this section, outside the normal range, hold blocks nobody placed? */
    public boolean isMade(int x, int sectionY, int z) {
        return isDeep(x, sectionY, z) || others.touching(x, sectionY, z) != null;
    }

    /** The block that stands for a whole section until it is loaded. */
    public BlockState missing(int x, int sectionY, int z) {
        Planet planet = others.touching(x, sectionY, z);
        if (planet != null) {
            return ModPlanets.isInside(planet.ground(), x, sectionY, z) ? planet.ground().rock() : AIR;
        }
        return isDeep(x, sectionY, z) ? home.rock() : AIR;
    }

    /** Highest section under this one that {@link #missing} takes for rock, or {@link #NOTHING}. */
    public int nextBelow(int x, int sectionY, int z) {
        int highest = others.nextBelow(x, sectionY, z);
        int deep = Math.min(sectionY, minSection) - 1;
        return deep > highest && isDeep(x, deep, z) ? deep : highest;
    }

    /** Can this chunk hold blocks nobody placed, outside the normal range? */
    public boolean hasGround(int chunkX, int chunkZ) {
        return home.rock() != null && home.hasChunk(chunkX, chunkZ) || hasPlanets(chunkX, chunkZ);
    }

    public boolean hasPlanets(int chunkX, int chunkZ) {
        return others.touchesChunk(chunkX, chunkZ);
    }

    /** Lowest height that may have ground, anywhere in this world. */
    public int lowest() {
        int lowest = home.rock() == null ? SectionPos.sectionToBlockCoord(minSection) : home.bottom();
        return Math.max(others.lowest(lowest), -WidePos.LIMIT);
    }

    /** Puts the blocks of other mods' planets in a section. Server only, any thread. */
    public void fillPlanets(LevelChunkSection section, int x, int y, int z) {
        others.fill(section, x, y, z);
    }

    /** Puts the planets of other mods at the normal heights of a chunk being made in space. */
    public void fillNormalRange(ChunkAccess chunk) {
        int x = ChunkPlace.x(chunk.getPos());
        int z = ChunkPlace.z(chunk.getPos());
        if (hasPlanets(x, z)) {
            for (int i = 0; i < chunk.getSectionsCount(); i++) {
                fillPlanets(chunk.getSections()[i], x, minSection + i, z);
            }
        }
    }
}
