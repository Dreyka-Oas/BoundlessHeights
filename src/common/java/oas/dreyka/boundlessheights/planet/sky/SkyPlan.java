package oas.dreyka.boundlessheights.planet.sky;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import oas.dreyka.boundlessheights.api.Planet;
import oas.dreyka.boundlessheights.api.Surroundings;

/**
 * What the settings of the server say about the sky of a world. Players receive it, so their games agree.
 *
 * @param sun null = no sun
 * @param moon null = no moon
 * @param spaceGravity pull between the planets, in percent
 * @param weatherTop height of the clouds: in the ground of the world itself nothing rains or snows from there up
 */
public record SkyPlan(Ball sun, Ball moon, int spaceGravity, int weatherTop) {
    /** Where the game draws its clouds in the overworld. */
    public static final int CLOUD_HEIGHT = 192;
    public static final int FULL_PERCENT = 100;

    public static double fraction(int percent) {
        return percent / (double) FULL_PERCENT;
    }

    /**
     * @param gravity in percent
     * @param snows whether the weather of the world reaches it
     */
    public record Ball(int x, int y, int z, int radius, int gravity, boolean snows) {
        private Ball(FriendlyByteBuf input) {
            this(input.readInt(), input.readInt(), input.readInt(), input.readVarInt(), input.readVarInt(), input.readBoolean());
        }

        private void write(FriendlyByteBuf output) {
            output.writeInt(x);
            output.writeInt(y);
            output.writeInt(z);
            output.writeVarInt(radius);
            output.writeVarInt(gravity);
            output.writeBoolean(snows);
        }
    }

    public static final SkyPlan DEFAULT = new SkyPlan(new Ball(-60_000, 2_000, 0, 1_500, 100, false),
        new Ball(60_000, 2_000, 0, 500, 16, false), 100, CLOUD_HEIGHT);

    public SkyPlan(FriendlyByteBuf input) {
        this(read(input), read(input), input.readVarInt(), input.readInt());
    }

    private static Ball read(FriendlyByteBuf input) {
        return input.readBoolean() ? new Ball(input) : null;
    }

    public void write(FriendlyByteBuf output) {
        write(output, sun);
        write(output, moon);
        output.writeVarInt(spaceGravity);
        output.writeInt(weatherTop);
    }

    private static void write(FriendlyByteBuf output, Ball ball) {
        output.writeBoolean(ball != null);
        if (ball != null) {
            ball.write(output);
        }
    }

    /** The planet as this plan wants it, or null when it is left out. Planets of other mods stay as they are. */
    public Planet apply(Planet planet) {
        if (planet instanceof Sun) {
            return sun == null ? null : new Sun(sun);
        }
        if (planet instanceof Moon) {
            return moon == null ? null : new Moon(moon);
        }
        return planet;
    }

    /** A mod that describes space itself has the last word. */
    public Surroundings apply(Surroundings space) {
        if (space != Surroundings.EMPTY_SPACE || spaceGravity == FULL_PERCENT) {
            return space;
        }
        double gravity = fraction(spaceGravity);
        return new Surroundings() {
            @Override
            public ResourceKey<Biome> biome(int x, int y, int z) {
                return space.biome(x, y, z);
            }

            @Override
            public double gravity() {
                return gravity;
            }

            @Override
            public boolean air() {
                return space.air();
            }

            @Override
            public float rain(Level level, float normal) {
                return space.rain(level, normal);
            }
        };
    }
}
