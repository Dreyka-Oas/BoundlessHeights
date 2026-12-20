package oas.dreyka.boundlessheights.mixin.client;

import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The drawn section at a packed place, null when out of the grid. */
@Mixin(ViewArea.class)
public interface ViewAreaInvoker {
    @Invoker("getRenderSection")
    SectionRenderDispatcher.RenderSection boundlessheights$section(long node);
}
