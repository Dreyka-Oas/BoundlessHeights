import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Checks, without starting the game, that every mixin still finds what it aims at.
 *
 * <p>usage: MixinCheck CLASSES_FOLDER GAME_JAR. Prints one line per miss; exit code 1 when there is one.
 */
public final class MixinCheck {
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/";
    private final GameJar game;
    private final TreeSet<String> misses = new TreeSet<>();

    private MixinCheck(GameJar game) {
        this.game = game;
    }

    public static void main(String[] arguments) throws IOException {
        MixinCheck check = new MixinCheck(new GameJar(new JarFile(arguments[1])));
        try (Stream<Path> files = Files.walk(Path.of(arguments[0]))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".class") && path.toString().contains("/mixin/")).toList()) {
                ClassNode node = new ClassNode();
                new ClassReader(Files.readAllBytes(file)).accept(node, 0);
                check.mixin(node);
            }
        }
        check.misses.forEach(System.out::println);
        System.out.println(check.misses.size() + " misses");
        System.exit(check.misses.isEmpty() ? 0 : 1);
    }

    private void mixin(ClassNode mixin) {
        AnnotationNode header = Notes.notes(mixin.visibleAnnotations, mixin.invisibleAnnotations)
            .filter(node -> node.desc.equals(MIXIN + "Mixin;")).findFirst().orElse(null);
        if (header == null) {
            return;
        }
        String name = mixin.name.substring(mixin.name.indexOf("/mixin/") + 7);
        List<ClassNode> targets = targets(name, header);
        for (FieldNode field : mixin.fields) {
            if (Notes.notes(field.visibleAnnotations, field.invisibleAnnotations).anyMatch(note -> note.desc.endsWith("/Shadow;"))) {
                field(name, targets, field.name, field.desc);
            }
        }
        for (MethodNode method : mixin.methods) {
            Notes.notes(method.visibleAnnotations, method.invisibleAnnotations).forEach(note -> method(name, targets, method, note));
        }
    }

    /** The classes of the game a mixin changes. */
    private List<ClassNode> targets(String name, AnnotationNode header) {
        List<String> names = new ArrayList<>();
        Notes.<Type>list(header, "value").forEach(type -> names.add(type.getInternalName()));
        names.addAll(Notes.list(header, "targets"));
        List<ClassNode> targets = new ArrayList<>();
        for (String target : names) {
            ClassNode node = game.find(target);
            if (node == null) {
                misses.add(name + ": no class " + target);
            } else {
                targets.add(node);
            }
        }
        return targets;
    }

    private void method(String name, List<ClassNode> targets, MethodNode method, AnnotationNode note) {
        if (note.desc.equals(MIXIN + "Shadow;") || note.desc.equals(MIXIN + "Overwrite;")) {
            member(name, targets, method.name, method.desc);
        } else if (note.desc.startsWith(MIXIN + "gen/")) {
            accessor(name, targets, method, note);
        } else if (Notes.value(note, "method") != null) {
            injector(name, targets, method, note);
        }
    }

    private void field(String name, List<ClassNode> targets, String field, String desc) {
        for (ClassNode target : targets) {
            if (target.fields.stream().noneMatch(other -> other.name.equals(field) && other.desc.equals(desc))) {
                misses.add(name + ": no field " + target.name + "." + field + " " + desc);
            }
        }
    }

    private void member(String name, List<ClassNode> targets, String method, String desc) {
        for (ClassNode target : targets) {
            if (target.methods.stream().noneMatch(other -> other.name.equals(method) && other.desc.equals(desc))) {
                misses.add(name + ": no method " + target.name + "." + method + desc);
            }
        }
    }

    private void accessor(String name, List<ClassNode> targets, MethodNode method, AnnotationNode note) {
        Object given = Notes.value(note, "value");
        if (note.desc.endsWith("Invoker;")) {
            member(name, targets, given == null ? method.name : (String) given, method.desc);
            return;
        }
        String field = given == null ? Character.toLowerCase(method.name.charAt(3)) + method.name.substring(4) : (String) given;
        Type[] arguments = Type.getArgumentTypes(method.desc);
        field(name, targets, field, (arguments.length == 1 ? arguments[0] : Type.getReturnType(method.desc)).getDescriptor());
    }

    private void injector(String name, List<ClassNode> targets, MethodNode handler, AnnotationNode note) {
        boolean optional = Integer.valueOf(0).equals(Notes.value(note, "require"));
        for (ClassNode target : targets) {
            List<MethodNode> found = new ArrayList<>();
            for (Object wanted : Notes.list(note, "method")) {
                String text = (String) wanted;
                List<MethodNode> here = target.methods.stream()
                    .filter(method -> text.equals("*") || text.equals(method.name) || text.equals(method.name + "*") || text.equals(method.name + method.desc)).toList();
                found.addAll(here);
            }
            if (found.isEmpty()) {
                misses.add(name + "." + handler.name + ": no method " + target.name + "." + Notes.list(note, "method"));
                continue;
            }
            for (Object at : Notes.list(note, "at")) {
                int uses = Points.uses(found, (AnnotationNode) at);
                Object ordinal = Notes.value((AnnotationNode) at, "ordinal");
                if (uses == 0 || ordinal != null && (int) ordinal >= uses) {
                    misses.add((optional ? "(optional) " : "") + name + "." + handler.name + ": in " + target.name + "." + Notes.list(note, "method") + " no "
                        + Notes.value((AnnotationNode) at, "target") + (uses == 0 ? "" : ", only " + uses));
                }
            }
        }
    }
}
