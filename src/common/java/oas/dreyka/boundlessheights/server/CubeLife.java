package oas.dreyka.boundlessheights.server;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import oas.dreyka.boundlessheights.compat.Game;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.cube.Cube;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.cube.LevelCubes;
import oas.dreyka.boundlessheights.cube.pos.ChunkPlace;
import oas.dreyka.boundlessheights.server.view.PlayerView;
import oas.dreyka.boundlessheights.server.view.Viewers;

/** Lets what is in the cubes live: random ticks, and what waits because every player is too far above or below. */
public final class CubeLife {
    private final ServerLevel level;
    private final LevelCubes cubes;
    private final Viewers viewers;

    CubeLife(ServerLevel level, LevelCubes cubes, Viewers viewers) {
        this.level = level;
        this.cubes = cubes;
        this.viewers = viewers;
    }

    /** Grass, crops, leaves and lava of the cubes, with the same odds as in normal sections. */
    public void randomTicks(LevelChunk chunk, int speed) {
        CubeColumn column = CubeColumn.of(chunk);
        if (column.isEmpty()) {
            return;
        }
        RandomSource random = level.getRandom();
        for (Cube cube : column.cubes()) {
            LevelChunkSection section = cube.section();
            if (!section.isRandomlyTicking() || isPaused(ChunkPlace.x(chunk.getPos()), cube.y(), ChunkPlace.z(chunk.getPos()))) {
                continue;
            }
            BlockPos origin = SectionPos.of(chunk.getPos(), cube.y()).origin();
            for (int i = 0; i < speed; i++) {
                int bits = random.nextInt();
                int x = bits & 15;
                int y = bits >> 8 & 15;
                int z = bits >> 16 & 15;
                BlockState state = section.getBlockState(x, y, z);
                FluidState fluid = state.getFluidState();
                if (state.isRandomlyTicking()) {
                    state.randomTick(level, origin.offset(x, y, z), random);
                }
                if (fluid.isRandomlyTicking()) {
                    fluid.randomTick(level, origin.offset(x, y, z), random);
                }
            }
        }
    }

    /** Creatures and objects high above or far below everyone wait, instead of keeping cubes loaded for nothing. */
    public boolean mayTick(Entity entity) {
        if (entity instanceof ServerPlayer || !cubes.isOutsideBlock(entity.getBlockY())) {
            return true;
        }
        SectionPos pos = SectionPos.of(entity);
        return entity.hasExactlyOnePlayerPassenger() || viewers.livesAt(pos.x(), pos.y(), pos.z(), simulationHeight());
    }

    private int simulationHeight() {
        return Settings.simulationHeight(level.getServer().getPlayerList().getSimulationDistance());
    }

    /**
     * Nothing grows, flows or runs in a cube that players see without being close enough in height. A chunk kept loaded
     * on purpose, with a command or by another mod, lives whole.
     */
    private boolean isPaused(int x, int y, int z) {
        int height = simulationHeight();
        return height < Settings.viewHeight(level.getServer().getPlayerList().getViewDistance())
            && viewers.isNear(x, y, z) && !viewers.livesAt(x, y, z, height) && !Game.isForced(level, ChunkPlace.key(x, z));
    }

    public boolean isPaused(BlockPos pos) {
        return cubes.isOutsideBlock(pos.getY())
            && isPaused(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getY()), SectionPos.blockToSectionCoord(pos.getZ()));
    }

    /** How far above or below a player things are still shown. */
    public int verticalSight() {
        return Math.max(level.getHeight(), (Settings.viewHeight(level.getServer().getPlayerList().getViewDistance()) + PlayerView.MARGIN) * 16);
    }
}
