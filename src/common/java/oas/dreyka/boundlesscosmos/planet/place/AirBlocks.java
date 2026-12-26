package oas.dreyka.boundlesscosmos.planet.place;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import oas.dreyka.boundlesscosmos.compat.Game;
import oas.dreyka.boundlesscosmos.config.Settings;

/** Plants and fire where there is no air. The two tags say which blocks these are: a data pack may change them. */
public final class AirBlocks {
    private static final TagKey<Block> PLANTS = TagKey.create(Registries.BLOCK, Game.id("needs_air"));
    private static final TagKey<Block> FLAMES = TagKey.create(Registries.BLOCK, Game.id("needs_air_to_burn"));

    private AirBlocks() {
    }

    public static boolean needsAir(BlockState state) {
        return Settings.air().plantsNeedAir() && state.is(PLANTS) || Settings.air().fireNeedsAir() && state.is(FLAMES);
    }

    /** @return true when the block had no air and is gone, so that nothing else happens to it */
    public static boolean suffocate(ServerLevel level, BlockPos pos, BlockState state) {
        boolean turf = Settings.air().plantsNeedAir() && (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MYCELIUM));
        if (!turf && !needsAir(state) || Air.at(level, pos)) {
            return false;
        }
        if (turf) {
            level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
        } else {
            level.destroyBlock(pos, true);
        }
        return true;
    }
}
