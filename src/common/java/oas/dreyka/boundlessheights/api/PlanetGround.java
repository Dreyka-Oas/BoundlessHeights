package oas.dreyka.boundlessheights.api;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Makes the blocks of a planet, one section (16 blocks on each axis) at a time, when a player first comes near.
 *
 * <p>Sections are made in any order and on several threads at once, and made again if nobody changed them: the same
 * section must always come out the same, whatever happened elsewhere.
 */
public interface PlanetGround {
    /** Answer of {@link #top} where there is nothing at all. */
    int NOTHING = Integer.MIN_VALUE;

    /** Height of the first free block above the ground, trees and buildings left out, or {@link #NOTHING}. */
    int top(int x, int z);

    /** Height of the lowest block of the ground. Asked only where there is one. */
    int bottom(int x, int z);

    /** The block the inside is mostly made of, which stands for what nobody has visited yet. */
    BlockState rock();

    /** Puts the blocks of one section. It is full of air at first. */
    void fill(PlanetSection section);
}
