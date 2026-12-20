package oas.boundlessy.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import oas.boundlessy.BoundlessY;

/**
 * What lies under a world where nothing is loaded yet.
 *
 * @param stateId network id of the block, or -1 for the void
 */
public record FloorPayload(Identifier dimension, int stateId) implements CustomPacketPayload {
    public static final Type<FloorPayload> TYPE = new Type<>(BoundlessY.id("floor"));
    public static final StreamCodec<FriendlyByteBuf, FloorPayload> CODEC = StreamCodec.ofMember(FloorPayload::write, FloorPayload::new);

    private FloorPayload(FriendlyByteBuf input) {
        this(input.readIdentifier(), input.readVarInt() - 1);
    }

    public static FloorPayload of(Identifier dimension, BlockState floor) {
        return new FloorPayload(dimension, floor == null ? -1 : Block.getId(floor));
    }

    private void write(FriendlyByteBuf output) {
        output.writeIdentifier(dimension);
        output.writeVarInt(stateId + 1);
    }

    public BlockState floor() {
        return stateId < 0 ? null : Block.stateById(stateId);
    }

    @Override
    public Type<FloorPayload> type() {
        return TYPE;
    }
}
