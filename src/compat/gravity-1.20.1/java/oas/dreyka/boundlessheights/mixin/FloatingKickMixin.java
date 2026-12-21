package oas.dreyka.boundlessheights.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import oas.dreyka.boundlessheights.planet.place.Gravity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Nobody is thrown out for staying long in the air where things fall slowly. Later versions do this by themselves. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class FloatingKickMixin {
    @Shadow
    public ServerPlayer player;

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 80))
    private int boundlessheights$timeInTheAir(int normal) {
        return (int) Math.ceil(normal / Math.max(1.0E-5, Math.min(1, Gravity.of(player))));
    }
}
