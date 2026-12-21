package oas.dreyka.boundlessheights.mixin;

import net.minecraft.server.commands.ForceLoadCommand;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import oas.dreyka.boundlessheights.cube.pos.WidePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Classes that keep everyone within 30 million blocks of the origin: the edge moves to where positions stop. */
@Mixin({Entity.class, Player.class, ServerGamePacketListenerImpl.class, ForceLoadCommand.class})
public abstract class WorldEdgeMixin {
    @ModifyConstant(method = "*", require = 0, constant = {
        @Constant(doubleValue = 2.0E7), @Constant(doubleValue = -2.0E7),
        @Constant(doubleValue = 3.0E7), @Constant(doubleValue = -3.0E7),
        @Constant(doubleValue = 2.9999999E7), @Constant(doubleValue = -2.9999999E7),
        @Constant(doubleValue = 3.0000512E7), @Constant(doubleValue = -3.0000512E7)})
    private static double boundlessheights$edge(double normal) {
        return Math.copySign(WidePos.LIMIT, normal);
    }

    @ModifyConstant(method = "*", require = 0, constant = {@Constant(intValue = 30000000), @Constant(intValue = -30000000)})
    private static int boundlessheights$blockEdge(int normal) {
        return Integer.signum(normal) * WidePos.LIMIT;
    }
}
