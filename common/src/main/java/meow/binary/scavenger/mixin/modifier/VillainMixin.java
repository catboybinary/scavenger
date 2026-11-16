package meow.binary.scavenger.mixin.modifier;

import meow.binary.scavenger.data.modifier.CustomBatAi;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes every mob aggressive towards players for the Villain modifier.
 * The mob constructor calls the (usually overridden) registerGoals method,
 * so hooking its return covers every mob, including mobs loaded from disk.
 */
@Mixin(Mob.class)
public abstract class VillainMixin {
    @Shadow
    @Final
    protected GoalSelector goalSelector;

    @Shadow
    @Final
    protected GoalSelector targetSelector;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void scavenger$makeHostile(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        Level level = self.level();

        if (!(level instanceof ServerLevel) || !Modifiers.isActive(Modifiers.VILLAIN, level)) {
            return;
        }

        AttributeMap attributes = self.getAttributes();
        if (!attributes.hasAttribute(Attributes.ATTACK_DAMAGE)) {
            AttributeMapAccessor accessor = (AttributeMapAccessor) (Object) attributes;
            AttributeInstance attackDamage = new AttributeInstance(Attributes.ATTACK_DAMAGE, accessor::scavenger$onAttributeModified);
            attackDamage.setBaseValue(3.0);
            accessor.scavenger$getAttributes().put(Attributes.ATTACK_DAMAGE, attackDamage);
        }

        if (self instanceof Enemy) {
            return;
        }

        // Frogs and axolotls are driven by brain activities, not by goal selectors.
        // Their target memory is filled by the hooked target sensors instead.
        boolean brainMover = self instanceof Frog || self instanceof Axolotl;

        if (!brainMover) {
            this.targetSelector.addGoal(0, new NearestAttackableTargetGoal<>(self, Player.class, true));
        }

        if (self instanceof PathfinderMob pathfinderMob && !brainMover) {
            double speedModifier = 1.2;
            if (self instanceof Villager || self instanceof WanderingTrader) {
                speedModifier = 0.7;
            }

            if (this.goalSelector.getAvailableGoals().stream().noneMatch(wrappedGoal -> wrappedGoal.getGoal() instanceof RangedAttackGoal)) {
                this.goalSelector.addGoal(0, new MeleeAttackGoal(pathfinderMob, speedModifier, false));
            }
        }
    }

    @Inject(method = "serverAiStep", at = @At("TAIL"))
    private void scavenger$tickSpecialMovers(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;

        // Bats fly around in their own tick method and ignore pathfinding goals.
        if (!(self instanceof Bat)) {
            return;
        }

        if (self.level() instanceof ServerLevel serverLevel && Modifiers.isActive(Modifiers.VILLAIN, serverLevel)) {
            CustomBatAi.tick(self, serverLevel);
        }
    }
}
