import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Checks, without starting the game, that every mixin still finds what it aims at.
 *
 * <p>usage: MixinCheck CLASSES_FOLDER GAME_JAR. Prints one line per miss; exit code 1 when there is one.
 */
public final class MixinCheck {
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/";
    private final JarFile game;
    private final Map<String, ClassNode> loaded = new HashMap<>();
    private final TreeSet<String> misses = new TreeSet<>();

    private MixinCheck(JarFile game) {
        this.game = game;
    }

    public static void main(String[] arguments) throws IOException {
        MixinCheck check = new MixinCheck(new JarFile(arguments[1]));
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

    private ClassNode find(String name) {
        return loaded.computeIfAbsent(name.replace('.', '/'), key -> {
            var entry = game.getEntry(key + ".class");
            if (entry == null) {
                return null;
            }
            try (var in = game.getInputStream(entry)) {
                ClassNode node = new ClassNode();
                new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG);
                return node;
            } catch (IOException error) {
                throw new java.io.UncheckedIOException(error);
            }
        });
    }

    private void mixin(ClassNode mixin) {
        AnnotationNode header = Stream.of(mixin.invisibleAnnotations, mixin.visibleAnnotations).filter(list -> list != null)
            .flatMap(List::stream).filter(node -> node.desc.equals(MIXIN + "Mixin;")).findFirst().orElse(null);
        if (header == null) {
            return;
        }
        String name = mixin.name.substring(mixin.name.indexOf("/mixin/") + 7);
        List<String> names = new ArrayList<>();
        this.<Type>list(header, "value").forEach(type -> names.add(type.getInternalName()));
        names.addAll(this.list(header, "targets"));
        List<ClassNode> targets = new ArrayList<>();
        for (String target : names) {
            ClassNode node = find(target);
            if (node == null) {
                misses.add(name + ": no class " + target);
            } else {
                targets.add(node);
            }
        }
        for (FieldNode field : mixin.fields) {
            if (has(field.visibleAnnotations, field.invisibleAnnotations, "Shadow;")) {
                for (ClassNode target : targets) {
                    if (target.fields.stream().noneMatch(other -> other.name.equals(field.name) && other.desc.equals(field.desc))) {
                        misses.add(name + ": no field " + target.name + "." + field.name + " " + field.desc);
                    }
                }
            }
        }
        for (MethodNode method : mixin.methods) {
            List<AnnotationNode> notes = new ArrayList<>();
            if (method.visibleAnnotations != null) {
                notes.addAll(method.visibleAnnotations);
            }
            if (method.invisibleAnnotations != null) {
                notes.addAll(method.invisibleAnnotations);
            }
            for (AnnotationNode note : notes) {
                if (note.desc.equals(MIXIN + "Shadow;") || note.desc.equals(MIXIN + "Overwrite;")) {
                    member(name, targets, method.name, method.desc);
                } else if (note.desc.startsWith(MIXIN + "gen/")) {
                    accessor(name, targets, method, note);
                } else if (value(note, "method") != null) {
                    injector(name, targets, method, note);
                }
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
        Object given = value(note, "value");
        if (note.desc.endsWith("Invoker;")) {
            member(name, targets, given == null ? method.name : (String) given, method.desc);
            return;
        }
        for (ClassNode target : targets) {
            String field = given == null ? Character.toLowerCase(method.name.charAt(3)) + method.name.substring(4) : (String) given;
            Type type = Type.getArgumentTypes(method.desc).length == 1 ? Type.getArgumentTypes(method.desc)[0] : Type.getReturnType(method.desc);
            if (target.fields.stream().noneMatch(other -> other.name.equals(field) && other.desc.equals(type.getDescriptor()))) {
                misses.add(name + ": no field " + target.name + "." + field + " " + type);
            }
        }
    }

    private void injector(String name, List<ClassNode> targets, MethodNode handler, AnnotationNode note) {
        boolean optional = Integer.valueOf(0).equals(value(note, "require"));
        for (ClassNode target : targets) {
            List<MethodNode> found = new ArrayList<>();
            for (Object wanted : list(note, "method")) {
                String text = (String) wanted;
                List<MethodNode> here = target.methods.stream()
                    .filter(method -> text.equals("*") || text.equals(method.name) || text.equals(method.name + "*") || text.equals(method.name + method.desc)).toList();
                found.addAll(here);
            }
            if (found.isEmpty()) {
                misses.add(name + "." + handler.name + ": no method " + target.name + "." + list(note, "method"));
                continue;
            }
            for (Object at : list(note, "at")) {
                int uses = uses(found, (AnnotationNode) at);
                Object ordinal = value((AnnotationNode) at, "ordinal");
                if (uses == 0 || ordinal != null && (int) ordinal >= uses) {
                    misses.add((optional ? "(optional) " : "") + name + "." + handler.name + ": in " + target.name + "." + list(note, "method") + " no "
                        + value((AnnotationNode) at, "target") + (uses == 0 ? "" : ", only " + uses));
                }
            }
        }
    }

    /** How many times the methods do what the injection point asks for; -1 for points that need no target. */
    private int uses(List<MethodNode> methods, AnnotationNode at) {
        String target = (String) value(at, "target");
        if (target == null || target.isEmpty()) {
            return 1;
        }
        int opcode = value(at, "opcode") == null ? -1 : (int) value(at, "opcode");
        int count = 0;
        for (MethodNode method : methods) {
            for (AbstractInsnNode node : method.instructions) {
                String text = switch (node) {
                    case MethodInsnNode call -> "L" + call.owner + ";" + call.name + call.desc;
                    case FieldInsnNode field -> "L" + field.owner + ";" + field.name + ":" + field.desc;
                    case TypeInsnNode type when type.getOpcode() == Opcodes.NEW -> type.desc;
                    default -> null;
                };
                if (text != null && (opcode == -1 || opcode == node.getOpcode()) && matches(text, target)) {
                    count++;
                }
            }
        }
        return count;
    }

    private static boolean matches(String text, String target) {
        // Names Fabric gives while running up to 1.21.11; the jar read here has those of Mojang.
        if (target.equals("method_31607()I")) {
            return matches(text, "getMinY()I") || matches(text, "getMinBuildHeight()I");
        }
        if (target.equals("method_31600()I")) {
            return matches(text, "getMaxY()I") || matches(text, "getMaxBuildHeight()I");
        }
        if (!target.contains("(") && !target.contains(":")) {
            String plain = target.startsWith("L") && target.endsWith(";") ? target.substring(1, target.length() - 1) : target;
            return text.equals(plain) || text.startsWith(target + "(") || text.startsWith(target + ":")
                || text.contains(";" + target + "(") || text.contains(";" + target + ":");
        }
        // A target may leave out the class that owns the member.
        return text.equals(target) || text.startsWith("L") && text.substring(text.indexOf(';') + 1).equals(target);
    }

    private static boolean has(List<AnnotationNode> visible, List<AnnotationNode> invisible, String end) {
        return Stream.of(visible == null ? List.<AnnotationNode>of() : visible, invisible == null ? List.<AnnotationNode>of() : invisible)
            .flatMap(List::stream).anyMatch(note -> note.desc.endsWith("/" + end));
    }

    private static Object value(AnnotationNode note, String key) {
        for (int i = 0; note.values != null && i < note.values.size(); i += 2) {
            if (note.values.get(i).equals(key)) {
                return note.values.get(i + 1);
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> list(AnnotationNode note, String key) {
        Object value = value(note, key);
        return value == null ? List.of() : value instanceof List<?> many ? (List<T>) many : List.of((T) value);
    }
}
