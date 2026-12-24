package meow.binary.scavenger.data.modifier;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;

public final class CustomBatAi {
    private static final double MOVE_SPEED = 0.22;

    private CustomBatAi() {
    }

    public static void tick(Mob mob, ServerLevel level) {
        if (!(mob instanceof Bat bat)) {
            return;
        }

        LivingEntity target = mob.getTarget();

        if (!isValidTarget(target)) {
            return;
        }

        bat.setResting(false);
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (mob.isWithinMeleeAttackRange(target) && mob.getSensing().hasLineOfSight(target)) {
            if (mob.tickCount % 20 == 0) {
                mob.swingForAttack(InteractionHand.MAIN_HAND);
                mob.doHurtTarget(level, target);
            }
            return;
        }

        double dx = target.getX() - mob.getX();
        double dy = (target.getY() + target.getBbHeight() * 0.5) - (mob.getY() + mob.getBbHeight() * 0.5);
        double dz = target.getZ() - mob.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        if (horizontal < 1.0E-4) {
            return;
        }

        double vx = dx / horizontal * MOVE_SPEED;
        double vz = dz / horizontal * MOVE_SPEED;
        double vy;

        if (mob.isInWater()) {
            vy = Math.clamp(dy * 0.15, -0.15, 0.15);
        } else {
            vy = Math.clamp(dy * 0.12, -0.12, 0.12);
        }

        mob.setDeltaMovement(vx, vy, vz);
        mob.setYRot((float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F);
        mob.yBodyRot = mob.getYRot();
        mob.yHeadRot = mob.getYRot();
    }

    private static boolean isValidTarget(LivingEntity target) {
        return target instanceof Player player && player.isAlive() && !player.isCreative() && !player.isSpectator();
    }
}
