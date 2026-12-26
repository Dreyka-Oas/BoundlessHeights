import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/** The classes of the game, each read once. */
final class GameJar {
    private final JarFile jar;
    private final Map<String, ClassNode> loaded = new HashMap<>();

    GameJar(JarFile jar) {
        this.jar = jar;
    }

    /** Null when the game has no such class. */
    ClassNode find(String name) {
        return loaded.computeIfAbsent(name.replace('.', '/'), key -> {
            var entry = jar.getEntry(key + ".class");
            if (entry == null) {
                return null;
            }
            try (var in = jar.getInputStream(entry)) {
                ClassNode node = new ClassNode();
                new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG);
                return node;
            } catch (IOException error) {
                throw new UncheckedIOException(error);
            }
        });
    }
}
