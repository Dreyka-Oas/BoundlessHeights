package oas.dreyka.boundlessheights.mixin.client;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;
import oas.dreyka.boundlessheights.client.ClientCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game lists the empty sections, all others being drawn. Above and below, nearly everything is empty and the list
 * would never end: there it lists the sections that do hold blocks. {@link ClientChunkCacheMixin} fills it that way.
 */
@Mixin(SectionOcclusionGraph.class)
public abstract class SectionOcclusionGraphMixin {
    @Shadow
    private ViewArea viewArea;

    @Shadow
    public abstract void schedulePropagationFrom(SectionRenderDispatcher.RenderSection section);

    @Redirect(method = "runUpdates", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;contains(J)Z", ordinal = 1, remap = false))
    private boolean boundlessheights$isEmpty(LongOpenHashSet emptySections, long section) {
        return emptySections.contains(section) != ClientCubes.isOuter(SectionPos.y(section));
    }

    @Inject(method = "updateEmptySections", at = @At("TAIL"))
    private void boundlessheights$showNewCubes(LongOpenHashSet added, LongOpenHashSet removed, CallbackInfo info) {
        var sections = added.iterator();
        while (viewArea != null && sections.hasNext()) {
            long node = sections.nextLong();
            if (ClientCubes.isOuter(SectionPos.y(node))) {
                SectionRenderDispatcher.RenderSection section = ((ViewAreaInvoker) viewArea).boundlessheights$section(node);
                if (section != null) {
                    schedulePropagationFrom(section);
                }
            }
        }
    }
}
