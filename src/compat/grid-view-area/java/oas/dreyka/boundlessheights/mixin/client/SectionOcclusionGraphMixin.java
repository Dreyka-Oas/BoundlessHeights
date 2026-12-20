package oas.dreyka.boundlessheights.mixin.client;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.core.SectionPos;
import oas.dreyka.boundlessheights.client.ClientCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The game lists the empty sections, all others being drawn. Above and below, nearly everything is empty and the list
 * would never end: there it lists the sections that do hold blocks. {@link ClientChunkCacheMixin} fills it that way.
 */
@Mixin(SectionOcclusionGraph.class)
public abstract class SectionOcclusionGraphMixin {
    @Redirect(method = "runUpdates", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;contains(J)Z", remap = false))
    private boolean boundlessheights$isEmpty(LongOpenHashSet emptySections, long section) {
        return emptySections.contains(section) != ClientCubes.isOuter(SectionPos.y(section));
    }
}
