package oas.dreyka.boundlessheights.cube;

/** Added to the game's height maps: heights that do not fit in their few bits, or null while the game's are enough. */
public interface WideHeightmap {
    int[] boundlessheights$wide();

    void boundlessheights$setWide(int[] heights);

    boolean boundlessheights$isOpaque(net.minecraft.world.level.block.state.BlockState state);
}
