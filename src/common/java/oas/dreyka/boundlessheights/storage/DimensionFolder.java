package oas.dreyka.boundlessheights.storage;

import java.nio.file.Path;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;

/** Folder where the game keeps the files of one dimension. */
public final class DimensionFolder {
    private DimensionFolder() {
    }

    public static Path of(MinecraftServer server, ResourceKey<Level> dimension) {
        return DimensionType.getStorageFolder(dimension, server.getWorldPath(LevelResource.ROOT));
    }
}
