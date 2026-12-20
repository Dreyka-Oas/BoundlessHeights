package oas.dreyka.boundlessheights.planet;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import oas.dreyka.boundlessheights.api.Planet;
import oas.dreyka.boundlessheights.api.PlanetBox;
import oas.dreyka.boundlessheights.api.PlanetGround;
import oas.dreyka.boundlessheights.api.PlanetSection;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.Surroundings;
import oas.dreyka.boundlessheights.cube.ChunkPlace;
import oas.dreyka.boundlessheights.cube.WidePos;
import oas.dreyka.boundlessheights.gen.GradientNoise;

/**
 * Where one world has ground, loaded or not: its own planet and those of other mods. The server and the players' games
 * answer alike, and any thread may ask.
 */
public final class WorldGround {
    public static final int NOTHING = PlanetGround.NOTHING;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final Level level;
    private final int minSection;
    private final Planet[] registered;
    private volatile Planet[] planets;
    private volatile Surroundings space;
    private final Map<ResourceKey<Biome>, Optional<Holder<Biome>>> biomes = new ConcurrentHashMap<>();
    private volatile SkyPlan sky = SkyPlan.DEFAULT;
    private volatile HomePlanet home = new HomePlanet(null, 0);

    public WorldGround(Level level, int minSection) {
        this.level = level;
        this.minSection = minSection;
        this.registered = Planets.in(level.dimension()).toArray(new Planet[0]);
        this.planets = registered;
        this.space = Planets.space(level.dimension());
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
        planets = Arrays.stream(registered).map(plan::apply).filter(Objects::nonNull).toArray(Planet[]::new);
        space = plan.apply(Planets.space(level.dimension()));
    }

    // What a place is like

    /** Null where nothing differs from the normal game. */
    public Surroundings at(int x, int y, int z) {
        for (Planet planet : planets) {
            if (planet.box().contains(x, y, z)) {
                return planet;
            }
        }
        return home.hasBlock(x, y, z) ? null : space;
    }

    public boolean isSpace(int x, int y, int z) {
        return !home.isEndless() && at(x, y, z) == space;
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
        if (isDeep(x, sectionY, z)) {
            return true;
        }
        for (Planet planet : planets) {
            if (planet.box().touchesSection(x, sectionY, z)) {
                return true;
            }
        }
        return false;
    }

    /** The block that stands for a whole section until it is loaded. */
    public BlockState missing(int x, int sectionY, int z) {
        for (Planet planet : planets) {
            if (planet.box().touchesSection(x, sectionY, z)) {
                return isInside(planet.ground(), x, sectionY, z) ? planet.ground().rock() : AIR;
            }
        }
        return isDeep(x, sectionY, z) ? home.rock() : AIR;
    }

    private static boolean isInside(PlanetGround ground, int x, int sectionY, int z) {
        int centerX = SectionPos.sectionToBlockCoord(x, 8);
        int centerZ = SectionPos.sectionToBlockCoord(z, 8);
        int top = ground.top(centerX, centerZ);
        int lowest = SectionPos.sectionToBlockCoord(sectionY);
        return top != NOTHING && lowest + 16 <= top && lowest >= ground.bottom(centerX, centerZ);
    }

    /** Highest section under this one that {@link #missing} takes for rock, or {@link #NOTHING}. */
    public int nextBelow(int x, int sectionY, int z) {
        int highest = NOTHING;
        for (Planet planet : planets) {
            PlanetBox box = planet.box();
            if (!box.touchesChunk(x, z)) {
                continue;
            }
            int top = planet.ground().top(SectionPos.sectionToBlockCoord(x, 8), SectionPos.sectionToBlockCoord(z, 8));
            if (top != NOTHING) {
                int section = Math.min(sectionY, Math.min(top >> 4, (box.maxY() >> 4) + 1)) - 1;
                if (section >= box.minY() >> 4 && isInside(planet.ground(), x, section, z)) {
                    highest = Math.max(highest, section);
                }
            }
        }
        int deep = Math.min(sectionY, minSection) - 1;
        return deep > highest && isDeep(x, deep, z) ? deep : highest;
    }

    /** Can this chunk hold blocks nobody placed, outside the normal range? */
    public boolean hasGround(int chunkX, int chunkZ) {
        return home.rock() != null && home.hasChunk(chunkX, chunkZ) || hasPlanets(chunkX, chunkZ);
    }

    public boolean hasPlanets(int chunkX, int chunkZ) {
        for (Planet planet : planets) {
            if (planet.box().touchesChunk(chunkX, chunkZ)) {
                return true;
            }
        }
        return false;
    }

    /** Lowest height that may have ground, anywhere in this world. */
    public int lowest() {
        int lowest = home.rock() == null ? SectionPos.sectionToBlockCoord(minSection) : home.bottom();
        for (Planet planet : planets) {
            lowest = Math.min(lowest, planet.box().minY());
        }
        return Math.max(lowest, -WidePos.LIMIT);
    }

    /** Puts the blocks of other mods' planets in a section. Server only, any thread. */
    public void fillPlanets(LevelChunkSection section, int x, int y, int z) {
        long seed = ((ServerLevel) level).getSeed();
        for (int i = planets.length - 1; i >= 0; i--) {
            if (planets[i].box().touchesSection(x, y, z)) {
                planets[i].ground().fill(new PlanetSection(section, SectionPos.sectionToBlockCoord(x), SectionPos.sectionToBlockCoord(y),
                    SectionPos.sectionToBlockCoord(z), seed, new SplittableRandom(GradientNoise.mixSeed(seed, x, y, z))));
            }
        }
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
