package oas.dreyka.boundlessheights.gen;

import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the ground under a world is made of.
 *
 * @param rock       the main block
 * @param patches    large blobs of other rocks
 * @param ores       ore veins
 * @param lavaPeriod a lava level comes back every so many blocks
 * @param lavaDepth  how many blocks of lava lie at the bottom of each period
 * @param caveWidth  how open the large caves are, 0 = none
 */
record DeepRocks(BlockState rock, List<Vein> patches, List<Vein> ores, int lavaPeriod, int lavaDepth, double caveWidth) {

    /** A vein: the block, how many tries per cube (the fraction is a chance) and how many blocks each. */
    record Vein(BlockState block, double tries, int size) {
        Vein(Block block, double tries, int size) {
            this(block.defaultBlockState(), tries, size);
        }
    }

    static final DeepRocks OVERWORLD = new DeepRocks(
        Blocks.DEEPSLATE.defaultBlockState(),
        List.of(new Vein(Blocks.TUFF, 0.25, 180)),
        List.of(
            new Vein(Blocks.DEEPSLATE_IRON_ORE, 0.9, 8),
            new Vein(Blocks.DEEPSLATE_COPPER_ORE, 0.4, 9),
            new Vein(Blocks.DEEPSLATE_REDSTONE_ORE, 0.9, 7),
            new Vein(Blocks.DEEPSLATE_GOLD_ORE, 0.45, 7),
            new Vein(Blocks.DEEPSLATE_LAPIS_ORE, 0.3, 6),
            new Vein(Blocks.DEEPSLATE_DIAMOND_ORE, 0.35, 6),
            new Vein(Blocks.DEEPSLATE_EMERALD_ORE, 0.05, 2)),
        64, 5, 0.40);

    static final DeepRocks NETHER = new DeepRocks(
        Blocks.NETHERRACK.defaultBlockState(),
        List.of(new Vein(Blocks.BLACKSTONE, 0.2, 180), new Vein(Blocks.BASALT, 0.15, 180), new Vein(Blocks.MAGMA_BLOCK, 0.1, 30)),
        List.of(
            new Vein(Blocks.NETHER_QUARTZ_ORE, 1.2, 12),
            new Vein(Blocks.NETHER_GOLD_ORE, 0.7, 9),
            new Vein(Blocks.GLOWSTONE, 0.12, 14),
            new Vein(Blocks.ANCIENT_DEBRIS, 0.08, 2)),
        96, 16, 0.22);
}
