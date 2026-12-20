package oas.boundlessy.cube;

/** Added to the game's height maps: heights that do not fit in their few bits, or null while the game's are enough. */
public interface WideHeightmap {
    int[] boundlessy$wide();

    void boundlessy$setWide(int[] heights);

    boolean boundlessy$isOpaque(net.minecraft.world.level.block.state.BlockState state);
}
