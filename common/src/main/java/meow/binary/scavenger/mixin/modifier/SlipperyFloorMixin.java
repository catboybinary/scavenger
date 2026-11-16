package meow.binary.scavenger.mixin.modifier;

import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LivingEntity.class)
public class SlipperyFloorMixin {
    @ModifyArg(method = "travelInAir", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;computeModifiedFriction(FF)F", ordinal = 0), index = 0)
    private float blockFriction(float friction) {
        LivingEntity entity = (LivingEntity) (Object) this;

        if (!Modifiers.isActive(Modifiers.SLIPPERY_FLOOR, entity.level())) {
            return friction;
        }

        return 0.999f;
    }
}
