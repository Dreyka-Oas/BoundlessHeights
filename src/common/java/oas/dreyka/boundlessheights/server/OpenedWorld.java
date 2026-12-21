package oas.dreyka.boundlessheights.server;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.nio.file.Path;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.storage.ServerLevelData;
import oas.dreyka.boundlessheights.config.Settings;
import oas.dreyka.boundlessheights.cube.CubeColumn;
import oas.dreyka.boundlessheights.gen.DeepGenerator;
import oas.dreyka.boundlessheights.planet.BoundedGenerator;
import oas.dreyka.boundlessheights.planet.HomePlanet;
import oas.dreyka.boundlessheights.planet.HomeSize;
import oas.dreyka.boundlessheights.planet.WorldGround;
import oas.dreyka.boundlessheights.storage.CubeData;
import oas.dreyka.boundlessheights.storage.CubeLoader;
import oas.dreyka.boundlessheights.storage.CubeStore;

/**
 * What a world gets once it is fully built: the generator of its deep ground, its cube files, and who loads and keeps
 * its cubes. Widths is set only in the main world of a dedicated server.
 */
record OpenedWorld(DeepGenerator generator, CubeStore store, CubeLoader loader, CubeKeeper keeper, WidthRules widths) {
    static OpenedWorld open(ServerCubes cubes, Path folder, String worldName, Long2ObjectMap<CubeColumn> active) {
        ServerLevel level = cubes.serverLevel();
        WorldGround ground = cubes.ground();
        Path own = folder.resolve("boundlessheights");
        DeepGenerator generator = DeepGenerator.forLevel(level);
        boolean isPlanet = level.dimension() == Level.OVERWORLD && level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator;
        boolean isNew = !((ServerLevelData) level.getLevelData()).isInitialized();
        int half = isPlanet ? HomeSize.of(own, isNew, Settings.homeHalf()) : 0;
        boolean hasRock = generator != null && half != HomePlanet.NOWHERE;
        ground.setHome(new HomePlanet(hasRock ? generator.rock() : null, half));
        ground.setSky(Settings.sky());
        ((BoundedGenerator) level.getChunkSource().getGenerator()).boundlessheights$setGround(ground);
        CubeStore store = new CubeStore(level, worldName, own);
        CubeLoader loader = new CubeLoader(level, ground, generator, store);
        CubeKeeper keeper = new CubeKeeper(cubes, store, active);
        WidthRules widths = level.dimension() == Level.OVERWORLD && level.getServer().isDedicatedServer() ? new WidthRules() : null;
        return new OpenedWorld(generator, store, loader, keeper, widths);
    }

    /** The plain game saved this chunk since, so the chunk file says nothing of its cubes: they set sky and heights right as they load. */
    void findAgain(LevelChunk chunk, CubeColumn column) {
        for (int sectionY : store.readList(chunk.getPos())) {
            column.stored().add(sectionY);
            loader.request(column, sectionY);
        }
    }

    /** Reads or makes the cube right away and puts it in place; null when there is nothing to load there. */
    LevelChunkSection install(CubeColumn column, int sectionY, CubeInstaller installer) {
        CubeData data = loader.load(column, sectionY);
        if (data == null) {
            return null;
        }
        data.cube().keepUntil(column.chunk().getLevel().getGameTime() + Settings.keepTicks());
        installer.install(column, data);
        return data.cube().section();
    }

    void tick(ServerCubes cubes) {
        if (widths != null) {
            widths.apply(cubes.serverLevel().getServer().getPlayerList());
        }
        cubes.viewers().update();
        cubes.installer().installReady(loader);
        keeper.sweep();
        cubes.installer().followLight();
        cubes.sender().sendChanges();
    }
}
