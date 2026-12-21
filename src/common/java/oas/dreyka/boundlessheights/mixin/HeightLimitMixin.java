package oas.dreyka.boundlessheights.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.item.ScaffoldingBlockItem;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WitherSkullBlock;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.pathfinder.FlyNodeEvaluator;
import net.minecraft.world.level.portal.PortalShape;
import oas.dreyka.boundlessheights.compat.Names;
import oas.dreyka.boundlessheights.cube.height.Heights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Classes that only compare a height with the limits of the world: pistons, doors, falling sand, beacons and so on. */
@Mixin({
    Bat.class, BeaconBlockEntity.class, BrushableBlock.class, ChorusFlowerBlock.class,
    DoorBlock.class, DoublePlantBlock.class, FallingBlock.class, FallingBlockEntity.class, FlyNodeEvaluator.class,
    Ghast.class, PathNavigation.class, PistonBaseBlock.class, PortalShape.class,
    ScaffoldingBlockItem.class, ServerGamePacketListenerImpl.class, Shulker.class, VineBlock.class, WitherSkullBlock.class
})
public abstract class HeightLimitMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = Names.MIN_Y, remap = false), require = 0)
    private static int boundlessheights$lowest(int normal) {
        return Heights.lowest(normal);
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = Names.MAX_Y, remap = false), require = 0)
    private static int boundlessheights$highest(int normal) {
        return Heights.highest(normal);
    }
}
