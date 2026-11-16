package meow.binary.scavenger.data.modifier;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/**
 * Replaces a mob sound with a random mob sound from the same category
 * (hurt, death or ambient).
 */
public final class MobSoundMixer {
    private static final List<SoundEvent> HURT_SOUNDS = List.of(
            SoundEvents.ZOMBIE_HURT,
            SoundEvents.SKELETON_HURT,
            SoundEvents.CREEPER_HURT,
            SoundEvents.SPIDER_HURT,
            SoundEvents.ENDERMAN_HURT,
            SoundEvents.HUSK_HURT,
            SoundEvents.DROWNED_HURT,
            SoundEvents.STRAY_HURT,
            SoundEvents.WITCH_HURT,
            SoundEvents.VILLAGER_HURT,
            SoundEvents.SHEEP_HURT,
            SoundEvents.HORSE_HURT,
            SoundEvents.FOX_HURT,
            SoundEvents.RABBIT_HURT,
            SoundEvents.LLAMA_HURT,
            SoundEvents.POLAR_BEAR_HURT,
            SoundEvents.PANDA_HURT,
            SoundEvents.GOAT_HURT,
            SoundEvents.TURTLE_HURT,
            SoundEvents.AXOLOTL_HURT,
            SoundEvents.BEE_HURT,
            SoundEvents.IRON_GOLEM_HURT,
            SoundEvents.BLAZE_HURT,
            SoundEvents.GHAST_HURT,
            SoundEvents.SLIME_HURT,
            SoundEvents.MAGMA_CUBE_HURT,
            SoundEvents.PHANTOM_HURT,
            SoundEvents.RAVAGER_HURT,
            SoundEvents.PILLAGER_HURT,
            SoundEvents.VINDICATOR_HURT,
            SoundEvents.EVOKER_HURT,
            SoundEvents.VEX_HURT,
            SoundEvents.SILVERFISH_HURT,
            SoundEvents.ENDERMITE_HURT,
            SoundEvents.SHULKER_HURT,
            SoundEvents.BAT_HURT,
            SoundEvents.SNOW_GOLEM_HURT,
            SoundEvents.WITHER_SKELETON_HURT
    );

    private static final List<SoundEvent> DEATH_SOUNDS = List.of(
            SoundEvents.ZOMBIE_DEATH,
            SoundEvents.SKELETON_DEATH,
            SoundEvents.CREEPER_DEATH,
            SoundEvents.SPIDER_DEATH,
            SoundEvents.ENDERMAN_DEATH,
            SoundEvents.HUSK_DEATH,
            SoundEvents.DROWNED_DEATH,
            SoundEvents.STRAY_DEATH,
            SoundEvents.WITCH_DEATH,
            SoundEvents.VILLAGER_DEATH,
            SoundEvents.SHEEP_DEATH,
            SoundEvents.HORSE_DEATH,
            SoundEvents.FOX_DEATH,
            SoundEvents.RABBIT_DEATH,
            SoundEvents.LLAMA_DEATH,
            SoundEvents.POLAR_BEAR_DEATH,
            SoundEvents.PANDA_DEATH,
            SoundEvents.GOAT_DEATH,
            SoundEvents.TURTLE_DEATH,
            SoundEvents.AXOLOTL_DEATH,
            SoundEvents.BEE_DEATH,
            SoundEvents.IRON_GOLEM_DEATH,
            SoundEvents.BLAZE_DEATH,
            SoundEvents.GHAST_DEATH,
            SoundEvents.SLIME_DEATH,
            SoundEvents.MAGMA_CUBE_DEATH,
            SoundEvents.PHANTOM_DEATH,
            SoundEvents.RAVAGER_DEATH,
            SoundEvents.PILLAGER_DEATH,
            SoundEvents.VINDICATOR_DEATH,
            SoundEvents.EVOKER_DEATH,
            SoundEvents.VEX_DEATH,
            SoundEvents.SILVERFISH_DEATH,
            SoundEvents.ENDERMITE_DEATH,
            SoundEvents.SHULKER_DEATH,
            SoundEvents.BAT_DEATH,
            SoundEvents.SNOW_GOLEM_DEATH,
            SoundEvents.WITHER_SKELETON_DEATH
    );

    private static final List<SoundEvent> AMBIENT_SOUNDS = List.of(
            SoundEvents.ZOMBIE_AMBIENT,
            SoundEvents.CREEPER_PRIMED,
            SoundEvents.SKELETON_AMBIENT,
            SoundEvents.SPIDER_AMBIENT,
            SoundEvents.ENDERMAN_AMBIENT,
            SoundEvents.HUSK_AMBIENT,
            SoundEvents.DROWNED_AMBIENT,
            SoundEvents.STRAY_AMBIENT,
            SoundEvents.WITCH_AMBIENT,
            SoundEvents.VILLAGER_AMBIENT,
            SoundEvents.SHEEP_AMBIENT,
            SoundEvents.HORSE_AMBIENT,
            SoundEvents.FOX_AMBIENT,
            SoundEvents.RABBIT_AMBIENT,
            SoundEvents.LLAMA_AMBIENT,
            SoundEvents.POLAR_BEAR_AMBIENT,
            SoundEvents.PANDA_AMBIENT,
            SoundEvents.GOAT_AMBIENT,
            SoundEvents.BLAZE_AMBIENT,
            SoundEvents.GHAST_AMBIENT,
            SoundEvents.PHANTOM_AMBIENT,
            SoundEvents.RAVAGER_AMBIENT,
            SoundEvents.PILLAGER_AMBIENT,
            SoundEvents.VINDICATOR_AMBIENT,
            SoundEvents.EVOKER_AMBIENT,
            SoundEvents.VEX_AMBIENT,
            SoundEvents.SILVERFISH_AMBIENT,
            SoundEvents.ENDERMITE_AMBIENT,
            SoundEvents.SHULKER_AMBIENT,
            SoundEvents.BAT_AMBIENT,
            SoundEvents.SNOW_GOLEM_AMBIENT,
            SoundEvents.WITHER_SKELETON_AMBIENT
    );

    private MobSoundMixer() {
    }

    public static SoundEvent mix(SoundEvent original, long worldSeed, int entityId) {
        if (original == null) {
            return null;
        }

        String path = original.location().getPath();
        List<SoundEvent> pool;

        if (path.contains(".hurt")) {
            pool = HURT_SOUNDS;
        } else if (path.contains(".death")) {
            pool = DEATH_SOUNDS;
        } else if (path.contains(".ambient")) {
            pool = AMBIENT_SOUNDS;
        } else {
            return original;
        }

        int hash = Long.hashCode(worldSeed);
        hash = 31 * hash + original.hashCode();
        hash = 31 * hash + entityId;
        return pool.get(Math.floorMod(hash, pool.size()));
    }
}
