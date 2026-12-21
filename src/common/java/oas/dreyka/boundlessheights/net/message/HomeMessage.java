package oas.dreyka.boundlessheights.net.message;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import oas.dreyka.boundlessheights.planet.HomePlanet;
import oas.dreyka.boundlessheights.planet.sky.SkyPlan;

/** The planet a world is: what lies under it where nothing is loaded yet, where it ends, and what floats around it. */
public record HomeMessage(ResourceKey<Level> dimension, HomePlanet planet, SkyPlan sky) implements Message {
    public static final MessageKind<HomeMessage> KIND = new MessageKind<>("home", HomeMessage.class, HomeMessage::new);

    private HomeMessage(FriendlyByteBuf input) {
        this(input.readResourceKey(Registries.DIMENSION), new HomePlanet(rock(input.readVarInt()), input.readVarInt()), new SkyPlan(input));
    }

    private static BlockState rock(int code) {
        return code == 0 ? null : Block.stateById(code - 1);
    }

    @Override
    public void write(FriendlyByteBuf output) {
        output.writeResourceKey(dimension);
        output.writeVarInt(planet.rock() == null ? 0 : Block.getId(planet.rock()) + 1);
        output.writeVarInt(planet.half());
        sky.write(output);
    }

    @Override
    public MessageKind<HomeMessage> kind() {
        return KIND;
    }
}
