import java.util.List;
import java.util.stream.Stream;
import org.objectweb.asm.tree.AnnotationNode;

/** Reads the annotations of a compiled class. */
final class Notes {
    private Notes() {
    }

    static Stream<AnnotationNode> notes(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        return Stream.of(visible == null ? List.<AnnotationNode>of() : visible, invisible == null ? List.<AnnotationNode>of() : invisible)
            .flatMap(List::stream);
    }

    static Object value(AnnotationNode note, String key) {
        for (int i = 0; note.values != null && i < note.values.size(); i += 2) {
            if (note.values.get(i).equals(key)) {
                return note.values.get(i + 1);
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    static <T> List<T> list(AnnotationNode note, String key) {
        Object value = value(note, key);
        return value == null ? List.of() : value instanceof List<?> many ? (List<T>) many : List.of((T) value);
    }
}
