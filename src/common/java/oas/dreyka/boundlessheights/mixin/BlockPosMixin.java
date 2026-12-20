package oas.dreyka.boundlessheights.mixin;

import net.minecraft.core.BlockPos;
import oas.dreyka.boundlessheights.cube.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/** Every packed position of the game goes through these four methods; they now leave 22 bits to the height. */
@Mixin(BlockPos.class)
public abstract class BlockPosMixin {
    /**
     * @author Dreyka Oas
     * @reason More bits for the height
     */
    @Overwrite
    public static int getX(long packed) {
        return WidePos.x(packed);
    }

    /**
     * @author Dreyka Oas
     * @reason More bits for the height
     */
    @Overwrite
    public static int getY(long packed) {
        return WidePos.y(packed);
    }

    /**
     * @author Dreyka Oas
     * @reason More bits for the height
     */
    @Overwrite
    public static int getZ(long packed) {
        return WidePos.z(packed);
    }

    /**
     * @author Dreyka Oas
     * @reason More bits for the height
     */
    @Overwrite
    public static long asLong(int x, int y, int z) {
        return WidePos.pack(x, y, z);
    }
}
