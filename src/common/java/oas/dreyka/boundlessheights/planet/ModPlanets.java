package oas.dreyka.boundlessheights.planet;

import java.util.Arrays;
import java.util.Objects;
import java.util.SplittableRandom;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunkSection;
import oas.dreyka.boundlessheights.api.Planet;
import oas.dreyka.boundlessheights.api.PlanetBox;
import oas.dreyka.boundlessheights.api.PlanetGround;
import oas.dreyka.boundlessheights.api.PlanetSection;
import oas.dreyka.boundlessheights.api.Planets;
import oas.dreyka.boundlessheights.api.Surroundings;
import oas.dreyka.boundlessheights.gen.GradientNoise;
import oas.dreyka.boundlessheights.planet.sky.SkyPlan;

/** The planets other mods put in one world, and its space around them, as the sky plan keeps them. Any thread. */
final class ModPlanets {
    private final Level level;
    private final Planet[] registered;
    private volatile Planet[] planets;
    private volatile Surroundings space;

    ModPlanets(Level level) {
        this.level = level;
        this.registered = Planets.in(level.dimension()).toArray(new Planet[0]);
        this.planets = registered;
        this.space = Planets.space(level.dimension());
    }

    void apply(SkyPlan plan) {
        planets = Arrays.stream(registered).map(plan::apply).filter(Objects::nonNull).toArray(Planet[]::new);
        space = plan.apply(Planets.space(level.dimension()));
    }

    Surroundings space() {
        return space;
    }

    /** The planet holding that block, or null. */
    Planet containing(int x, int y, int z) {
        for (Planet planet : planets) {
            if (planet.box().contains(x, y, z)) {
                return planet;
            }
        }
        return null;
    }

    /** The first planet whose box touches that section, or null. */
    Planet touching(int x, int sectionY, int z) {
        for (Planet planet : planets) {
            if (planet.box().touchesSection(x, sectionY, z)) {
                return planet;
            }
        }
        return null;
    }

    boolean touchesChunk(int chunkX, int chunkZ) {
        for (Planet planet : planets) {
            if (planet.box().touchesChunk(chunkX, chunkZ)) {
                return true;
            }
        }
        return false;
    }

    static boolean isInside(PlanetGround ground, int x, int sectionY, int z) {
        int centerX = SectionPos.sectionToBlockCoord(x, 8);
        int centerZ = SectionPos.sectionToBlockCoord(z, 8);
        int top = ground.top(centerX, centerZ);
        int lowest = SectionPos.sectionToBlockCoord(sectionY);
        return top != PlanetGround.NOTHING && lowest + 16 <= top && lowest >= ground.bottom(centerX, centerZ);
    }

    /** Highest section under this one that a planet fills with rock, or {@link PlanetGround#NOTHING}. */
    int nextBelow(int x, int sectionY, int z) {
        int highest = PlanetGround.NOTHING;
        for (Planet planet : planets) {
            PlanetBox box = planet.box();
            if (!box.touchesChunk(x, z)) {
                continue;
            }
            int top = planet.ground().top(SectionPos.sectionToBlockCoord(x, 8), SectionPos.sectionToBlockCoord(z, 8));
            if (top != PlanetGround.NOTHING) {
                int section = Math.min(sectionY, Math.min(top >> 4, (box.maxY() >> 4) + 1)) - 1;
                if (section >= box.minY() >> 4 && isInside(planet.ground(), x, section, z)) {
                    highest = Math.max(highest, section);
                }
            }
        }
        return highest;
    }

    /** The lowest of the planets' bottoms and of the given height. */
    int lowest(int height) {
        int lowest = height;
        for (Planet planet : planets) {
            lowest = Math.min(lowest, planet.box().minY());
        }
        return lowest;
    }

    /** Puts the blocks of the planets in a section, the last planet first. Server only. */
    void fill(LevelChunkSection section, int x, int y, int z) {
        long seed = ((ServerLevel) level).getSeed();
        for (int i = planets.length - 1; i >= 0; i--) {
            if (planets[i].box().touchesSection(x, y, z)) {
                planets[i].ground().fill(new PlanetSection(section, SectionPos.sectionToBlockCoord(x), SectionPos.sectionToBlockCoord(y),
                    SectionPos.sectionToBlockCoord(z), seed, new SplittableRandom(GradientNoise.mixSeed(seed, x, y, z))));
            }
        }
    }
}
