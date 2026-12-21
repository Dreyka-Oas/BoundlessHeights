package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.SectionPos;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/** Same as {@link BlockPosMixin}, for the packed position of a section. */
@Mixin(SectionPos.class)
public abstract class SectionPosMixin {
    /**
     * @author Dreyka Oas
     * @reason Room for any distance
     */
    @Overwrite
    public static int x(long packed) {
        return WidePos.sectionX(packed);
    }

    /**
     * @author Dreyka Oas
     * @reason Room for any distance
     */
    @Overwrite
    public static int y(long packed) {
        return WidePos.sectionY(packed);
    }

    /**
     * @author Dreyka Oas
     * @reason Room for any distance
     */
    @Overwrite
    public static int z(long packed) {
        return WidePos.sectionZ(packed);
    }

    /**
     * @author Dreyka Oas
     * @reason Room for any distance
     */
    @Overwrite
    public static long asLong(int x, int y, int z) {
        return WidePos.packSection(x, y, z);
    }

    /**
     * @author Dreyka Oas
     * @reason Room for any distance
     */
    @Overwrite
    public static long blockToSection(long block) {
        return WidePos.sectionOf(block);
    }

    /**
     * @author Dreyka Oas
     * @reason Room for any distance
     */
    @Overwrite
    public static long getZeroNode(long section) {
        return WidePos.column(section);
    }
}
