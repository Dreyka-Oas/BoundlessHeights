package oas.dreyka.boundlessheights.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * What a place in a world feels like: a planet, or the space between planets.
 *
 * <p>The biome carries most of it, as everywhere in the game: temperature, rain or snow, colours, fog, music, creatures
 * that appear. Give your own biome to change them. Answers are asked very often and from several threads, on the server
 * and on each player's game alike: they must be quick, always the same, and change nothing.
 */
public interface Surroundings {
    /** Empty space, used until {@link Planets#setSpace} says otherwise. */
    Surroundings EMPTY_SPACE = new Surroundings() {
        @Override
        public ResourceKey<Biome> biome(int x, int y, int z) {
            return Biomes.THE_VOID;
        }

        @Override
        public float rain(Level level, float normal) {
            return 0;
        }

        @Override
        public boolean air() {
            return false;
        }
    };

    /** Biome of a block, or null to keep the one the game made there. */
    default ResourceKey<Biome> biome(int x, int y, int z) {
        return null;
    }

    /** How strongly things are pulled down: 1 = as usual, 0.16 = like on the Moon, 0 = they float. */
    default double gravity() {
        return 1;
    }

    /** Can one breathe there? Without air creatures suffocate, plants die and fire goes out. */
    default boolean air() {
        return true;
    }

    /** Is it so hot that creatures catch fire there? Those fire never hurts are left alone. */
    default boolean burns() {
        return false;
    }

    /**
     * How hard it rains or snows, from 0 to 1.
     *
     * @param normal the weather of the world itself, the answer to give to simply follow it
     */
    default float rain(Level level, float normal) {
        return normal;
    }
}
