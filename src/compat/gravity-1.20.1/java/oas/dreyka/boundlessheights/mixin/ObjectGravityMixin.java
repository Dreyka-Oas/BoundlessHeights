package oas.dreyka.boundlessheights.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import oas.dreyka.boundlessheights.planet.place.Gravity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Objects fall as fast as the planet pulls; this version writes the number in each of them. */
@Mixin({ItemEntity.class, FallingBlockEntity.class, PrimedTnt.class})
public abstract class ObjectGravityMixin {
    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = -0.04))
    private double boundlessheights$gravityOfPlace(double normal) {
        return normal * Gravity.of((Entity) (Object) this);
    }
}
