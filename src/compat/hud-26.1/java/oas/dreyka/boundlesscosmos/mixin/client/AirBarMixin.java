package oas.dreyka.boundlesscosmos.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import oas.dreyka.boundlesscosmos.client.air.ClientAir;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the air bar, along with the boss bars: every loader draws those each frame the screen shows its bars. */
@Mixin(BossHealthOverlay.class)
public abstract class AirBarMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void boundlesscosmos$airBar(GuiGraphicsExtractor graphics, CallbackInfo info) {
        int filled = ClientAir.filled();
        if (filled < 0) {
            return;
        }
        int x = graphics.guiWidth() / 2 + ClientAir.RIGHT_OF_MIDDLE;
        int y = graphics.guiHeight() - ClientAir.ABOVE_BOTTOM;
        graphics.fill(x - 1, y - 1, x + ClientAir.WIDTH + 1, y + ClientAir.HEIGHT + 1, ClientAir.FRAME);
        graphics.fill(x, y, x + filled, y + ClientAir.HEIGHT, ClientAir.FILL);
    }
}
