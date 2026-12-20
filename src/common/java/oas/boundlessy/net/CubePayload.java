package oas.boundlessy.net;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.LevelChunkSection;
import oas.boundlessy.BoundlessY;

/** One cube with its light and block entities. */
public record CubePayload(int x, int y, int z, byte[] blocks, byte[] sky, byte[] light, List<Entity> entities) implements CustomPacketPayload {
    public static final Type<CubePayload> TYPE = new Type<>(BoundlessY.id("cube"));
    public static final StreamCodec<FriendlyByteBuf, CubePayload> CODEC = StreamCodec.ofMember(CubePayload::write, CubePayload::read);

    /** A block entity: its place in the cube (y, z, x on 4 bits each), its type and its data. */
    public record Entity(int place, BlockEntityType<?> type, CompoundTag data) {
    }

    public static byte[] bytesOf(LevelChunkSection section) {
        byte[] bytes = new byte[section.getSerializedSize()];
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes));
        buffer.writerIndex(0);
        section.write(buffer);
        return bytes;
    }

    public void readBlocksInto(LevelChunkSection section) {
        section.read(new FriendlyByteBuf(Unpooled.wrappedBuffer(blocks)));
    }

    private static CubePayload read(FriendlyByteBuf input) {
        int x = input.readVarInt();
        int y = input.readVarInt();
        int z = input.readVarInt();
        byte[] blocks = input.readByteArray();
        byte[] sky = LayerBytes.read(input);
        byte[] light = LayerBytes.read(input);
        List<Entity> entities = new ArrayList<>();
        for (int i = input.readVarInt(); i > 0; i--) {
            entities.add(new Entity(input.readVarInt(), BuiltInRegistries.BLOCK_ENTITY_TYPE.byId(input.readVarInt()), input.readNbt()));
        }
        return new CubePayload(x, y, z, blocks, sky, light, entities);
    }

    private void write(FriendlyByteBuf output) {
        output.writeVarInt(x);
        output.writeVarInt(y);
        output.writeVarInt(z);
        output.writeByteArray(blocks);
        LayerBytes.write(output, sky);
        LayerBytes.write(output, light);
        output.writeVarInt(entities.size());
        for (Entity entity : entities) {
            output.writeVarInt(entity.place());
            output.writeVarInt(BuiltInRegistries.BLOCK_ENTITY_TYPE.getId(entity.type()));
            output.writeNbt(entity.data());
        }
    }

    @Override
    public Type<CubePayload> type() {
        return TYPE;
    }
}
