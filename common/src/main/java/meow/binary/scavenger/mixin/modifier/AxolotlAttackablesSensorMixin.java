package meow.binary.scavenger.mixin.modifier;

import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.AxolotlAttackablesSensor;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AxolotlAttackablesSensor.class)
public class AxolotlAttackablesSensorMixin {
    @Inject(method = "isMatchingEntity", at = @At("HEAD"), cancellable = true)
    private void scavenger$villainTargetsPlayers(ServerLevel level, LivingEntity body, LivingEntity candidate, CallbackInfoReturnable<Boolean> cir) {
        if (candidate instanceof Player player
                && !player.isCreative()
                && !player.isSpectator()
                && Modifiers.isActive(Modifiers.VILLAIN, level)
                && body.closerThan(candidate, AxolotlAttackablesSensor.TARGET_DETECTION_DISTANCE)) {
            cir.setReturnValue(Sensor.isEntityAttackable(level, body, candidate));
        }
    }
}
