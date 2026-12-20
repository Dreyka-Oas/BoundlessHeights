package oas.boundlessy.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import oas.boundlessy.client.ClientCubes;
import oas.boundlessy.client.SectionGrid;
import oas.boundlessy.compat.ClientGame;
import oas.boundlessy.compat.Game;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes the grid of drawn sections follow the camera on Y: see {@link SectionGrid}. */
@Mixin(ViewArea.class)
public abstract class ViewAreaMixin {
    @Shadow
    @Final
    protected Level level;

    /** Layers of the grid when it follows the camera, 0 when it keeps to the normal world. Set by the constructor. */
    @Unique
    private int boundlessy$layers;
    /** Section height of the camera; also read by the thread that searches the visible sections. */
    @Unique
    private volatile int boundlessy$cameraY;

    @ModifyExpressionValue(method = "setViewDistance", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getSectionsCount()I"))
    private int boundlessy$countLayers(int normal, int renderDistance) {
        boundlessy$layers = ClientCubes.isActive() ? SectionGrid.reach(renderDistance) * 2 + 1 : 0;
        return boundlessy$layers == 0 ? normal : boundlessy$layers;
    }

    @Inject(method = "repositionCamera", at = @At("HEAD"))
    private void boundlessy$followCamera(double x, double z, CallbackInfo info) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            boundlessy$cameraY = SectionPos.blockToSectionCoord(player.getBlockY());
        }
    }

    /** The game works out the height of a layer from the bottom of the world. */
    @ModifyVariable(method = "repositionCamera", at = @At("STORE"), ordinal = 11)
    private int boundlessy$heightOfLayer(int normal) {
        if (boundlessy$layers == 0) {
            return normal;
        }
        int layer = SectionPos.blockToSectionCoord(normal - Game.minY(level));
        return SectionPos.sectionToBlockCoord(SectionGrid.heightOf(layer, boundlessy$cameraY, boundlessy$layers));
    }

    @ModifyVariable(method = "setDirty", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int boundlessy$layerToRedraw(int sectionY) {
        return boundlessy$layers == 0 ? sectionY : sectionY + SectionPos.blockToSectionCoord(Game.minY(level));
    }

    /** Gives the height this block would have in a grid that does not move, or one below it when it is out of reach. */
    @ModifyExpressionValue(method = ClientGame.GRID_SEARCH, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getY()I"))
    private int boundlessy$heightInGrid(int y) {
        if (boundlessy$layers == 0) {
            return y;
        }
        int sectionY = SectionPos.blockToSectionCoord(y);
        boolean inside = Math.abs(sectionY - boundlessy$cameraY) <= boundlessy$layers / 2;
        return Game.minY(level) + (inside ? SectionPos.sectionToBlockCoord(SectionGrid.layerOf(sectionY, boundlessy$layers)) : -1);
    }
}
