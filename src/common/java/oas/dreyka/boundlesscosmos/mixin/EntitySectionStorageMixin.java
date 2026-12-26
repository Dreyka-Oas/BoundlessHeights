package oas.dreyka.boundlesscosmos.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.Arrays;
import java.util.stream.LongStream;
import net.minecraft.core.SectionPos;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.phys.AABB;
import oas.dreyka.boundlesscosmos.cube.height.SectionColumns;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The game finds the creatures of an area by walking through packed positions in order. Packed positions no longer
 * follow each other in space, so the heights in use are kept per chunk instead.
 */
@Mixin(EntitySectionStorage.class)
public abstract class EntitySectionStorageMixin<T extends EntityAccess> {
    @Shadow
    @Final
    private Long2ObjectMap<EntitySection<T>> sections;
    @Unique
    private final SectionColumns boundlesscosmos$columns = new SectionColumns();

    @Inject(method = "createSection", at = @At("HEAD"))
    private void boundlesscosmos$remember(long section, CallbackInfoReturnable<EntitySection<T>> info) {
        boundlesscosmos$columns.add(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section));
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void boundlesscosmos$forget(long section, CallbackInfo info) {
        boundlesscosmos$columns.remove(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section));
    }

    /**
     * @author Dreyka Oas
     * @reason Packed positions are not in order any more
     */
    @Overwrite
    public void forEachAccessibleNonEmptySection(AABB box, AbortableIterationConsumer<EntitySection<T>> output) {
        int minY = SectionPos.posToSectionCoord(box.minY - 4.0);
        int maxY = SectionPos.posToSectionCoord(box.maxY);
        SectionColumns.Area area = new SectionColumns.Area(
            SectionPos.posToSectionCoord(box.minX - 2.0), SectionPos.posToSectionCoord(box.minZ - 2.0),
            SectionPos.posToSectionCoord(box.maxX + 2.0), SectionPos.posToSectionCoord(box.maxZ + 2.0));
        boundlesscosmos$columns.visit(area, (x, z, heights) -> {
            for (int y : heights) {
                if (y < minY || y > maxY) {
                    continue;
                }
                EntitySection<T> section = sections.get(SectionPos.asLong(x, y, z));
                if (section != null && !section.isEmpty() && section.getStatus().isAccessible() && output.accept(section).shouldAbort()) {
                    return false;
                }
            }
            return true;
        });
    }

    /**
     * @author Dreyka Oas
     * @reason Packed positions are not in order any more
     */
    @Overwrite
    public LongStream getExistingSectionPositionsInChunk(long chunk) {
        int x = ChunkPos.getX(chunk);
        int z = ChunkPos.getZ(chunk);
        return Arrays.stream(boundlesscosmos$columns.heights(x, z)).mapToLong(y -> SectionPos.asLong(x, y, z));
    }
}
