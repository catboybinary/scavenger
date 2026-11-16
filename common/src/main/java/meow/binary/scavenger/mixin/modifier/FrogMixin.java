package meow.binary.scavenger.mixin.modifier;

import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Frog.class)
public class FrogMixin {
    @Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
    private static void scavenger$villainTargetsPlayers(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player player
                && !player.isCreative()
                && !player.isSpectator()
                && entity.level() instanceof ServerLevel level
                && Modifiers.isActive(Modifiers.VILLAIN, level)) {
            cir.setReturnValue(true);
        }
    }
}
