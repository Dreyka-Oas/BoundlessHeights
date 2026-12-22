package oas.dreyka.boundlesscosmos.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiSection;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import oas.dreyka.boundlesscosmos.cube.pos.ChunkPlace;
import oas.dreyka.boundlesscosmos.cube.CubeColumn;
import oas.dreyka.boundlesscosmos.server.PoiSections;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Villagers and portals searching a chunk also find what is in its loaded cubes. */
@Mixin(PoiManager.class)
public abstract class PoiManagerMixin {
    @ModifyReturnValue(method = "getInChunk", at = @At("RETURN"))
    private Stream<PoiRecord> boundlesscosmos$addCubes(Stream<PoiRecord> records, Predicate<Holder<PoiType>> predicate, ChunkPos pos, PoiManager.Occupancy occupancy) {
        @SuppressWarnings("unchecked")
        PoiSections<PoiSection> sections = (PoiSections<PoiSection>) this;
        ServerLevel level = sections.boundlesscosmos$level();
        LevelChunk chunk = level == null ? null : level.getChunkSource().getChunkNow(ChunkPlace.x(pos), ChunkPlace.z(pos));
        if (chunk == null || CubeColumn.of(chunk).isEmpty()) {
            return records;
        }
        return Stream.concat(records, CubeColumn.of(chunk).cubes().stream()
            .map(cube -> sections.boundlesscosmos$known(SectionPos.asLong(ChunkPlace.x(pos), cube.y(), ChunkPlace.z(pos))))
            .flatMap(Optional::stream)
            .flatMap(section -> section.getRecords(predicate, occupancy)));
    }
}
