package oas.dreyka.boundlessheights.net;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What lies under a world where nothing is loaded yet.
 *
 * @param stateId network id of the block, or -1 for the void
 */
public record FloorMessage(ResourceKey<Level> dimension, int stateId) implements Message {
    public static final MessageKind<FloorMessage> KIND = new MessageKind<>("floor", FloorMessage.class, FloorMessage::new);

    private FloorMessage(FriendlyByteBuf input) {
        this(input.readResourceKey(Registries.DIMENSION), input.readVarInt() - 1);
    }

    public static FloorMessage of(ResourceKey<Level> dimension, BlockState floor) {
        return new FloorMessage(dimension, floor == null ? -1 : Block.getId(floor));
    }

    @Override
    public void write(FriendlyByteBuf output) {
        output.writeResourceKey(dimension);
        output.writeVarInt(stateId + 1);
    }

    public BlockState floor() {
        return stateId < 0 ? null : Block.stateById(stateId);
    }

    @Override
    public MessageKind<FloorMessage> kind() {
        return KIND;
    }
}
