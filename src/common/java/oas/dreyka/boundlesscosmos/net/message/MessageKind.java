package oas.dreyka.boundlesscosmos.net.message;

import java.util.List;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;

/** One sort of message: its name on the wire, its class and how to read it. */
public record MessageKind<T extends Message>(String name, Class<T> type, Function<FriendlyByteBuf, T> reader) {
    /** All those sent while playing; {@link HelloMessage} comes before. */
    public static List<MessageKind<?>> inGame() {
        return List.of(HomeMessage.KIND, ColumnMessage.KIND, CubeMessage.KIND, LightMessage.KIND, ForgetMessage.KIND, AirMessage.KIND,
            NightMessage.KIND);
    }
}
