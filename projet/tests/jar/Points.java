import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Looks in the methods of the game for what an injection point aims at. */
final class Points {
    private Points() {
    }

    /** How many times the methods do what the injection point asks for; -1 for points that need no target. */
    static int uses(List<MethodNode> methods, AnnotationNode at) {
        String target = (String) Notes.value(at, "target");
        if (target == null || target.isEmpty()) {
            return 1;
        }
        int opcode = Notes.value(at, "opcode") == null ? -1 : (int) Notes.value(at, "opcode");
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
}
