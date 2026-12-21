package oas.dreyka.boundlessheights.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import oas.dreyka.boundlessheights.net.message.Message;
import oas.dreyka.boundlessheights.net.message.MessageKind;

/** Where NeoForge and Forge bring the messages. Kept apart so that a dedicated server never loads a client class. */
public final class ClientReceiver implements ClientMessages.Receivers {
    private static final ClientReceiver INSTANCE = new ClientReceiver();

    private final Map<MessageKind<?>, Consumer<Message>> actions = new HashMap<>();

    private ClientReceiver() {
        ClientMessages.listen(this);
    }

    public static void onHello() {
        ClientMessages.onHello();
    }

    public static void onMessage(Message message) {
        INSTANCE.actions.get(message.kind()).accept(message);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Message> void on(MessageKind<T> kind, BiConsumer<ClientCubes, T> action) {
        actions.put(kind, message -> ClientMessages.handle((T) message, action));
    }
}
