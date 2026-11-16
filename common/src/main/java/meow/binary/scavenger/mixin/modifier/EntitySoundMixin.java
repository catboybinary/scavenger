package meow.binary.scavenger.mixin.modifier;

import meow.binary.scavenger.client.ClientScavengerData;
import meow.binary.scavenger.data.modifier.MobSoundMixer;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
public class EntitySoundMixin {
    @ModifyVariable(
            method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private SoundEvent scavenger$mixUpMobSound(SoundEvent sound) {
        Entity entity = (Entity) (Object) this;

        if (sound == null || !(entity instanceof Mob mob)) {
            return sound;
        }

        Level level = mob.level();
        if (level == null || !Modifiers.isActive(Modifiers.LYING_MOBS, level)) {
            return sound;
        }

        long worldSeed = level instanceof ServerLevel serverLevel
                ? serverLevel.getSeed()
                : ClientScavengerData.worldSeed;
        return MobSoundMixer.mix(sound, worldSeed, mob.getId());
    }
}
