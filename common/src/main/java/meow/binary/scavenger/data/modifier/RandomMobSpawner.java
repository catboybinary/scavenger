package meow.binary.scavenger.data.modifier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static meow.binary.scavenger.Scavenger.CONFIG;


public final class RandomMobSpawner {
    private static final long INTERVAL_TICKS = 30L * 20L;
    private static final int SPAWN_ATTEMPTS = 16;
    private static final int NEARBY_RADIUS = 4;

    /**
     * Bosses and mini-bosses are never part of the default pool, even though
     * they are technically hostile.
     */
    private static final Set<String> BOSS_IDS = Set.of(
            "minecraft:ender_dragon",
            "minecraft:wither",
            "minecraft:warden",
            "minecraft:elder_guardian"
    );

    private static List<EntityType<?>> hostileMobs;
    private static List<Identifier> cachedBlacklistIds;
    private static Set<EntityType<?>> cachedBlacklist = Set.of();

    private RandomMobSpawner() {
    }

    public static void tick(ServerPlayer player) {
        if ((player.level().getGameTime() - 2) % INTERVAL_TICKS != 0) {
            return;
        }
        spawn(player);
    }

    private static void spawn(ServerPlayer player) {
        ServerLevel level = player.level();
        Random random = new Random(level.getSeed() ^ (level.getGameTime() * 0x9E3779B97F4A7C15L));
        EntityType<?> type = pickMob(level, random);
        if (type == null) {
            return;
        }

        for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 5.0 + random.nextDouble() * 7.0;
            int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            int y = Mth.floor(player.getY()) + random.nextInt(3) - 1;

            if (trySpawnAt(level, player, type, new BlockPos(x, y, z))) {
                return;
            }
        }

        BlockPos center = player.blockPosition();
        List<BlockPos> nearby = new ArrayList<>();

        for (int dx = -NEARBY_RADIUS; dx <= NEARBY_RADIUS; dx++) {
            for (int dz = -NEARBY_RADIUS; dz <= NEARBY_RADIUS; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }

                for (int dy = -1; dy <= 2; dy++) {
                    nearby.add(center.offset(dx, dy, dz));
                }
            }
        }

        Collections.shuffle(nearby, random);

        for (BlockPos pos : nearby) {
            if (trySpawnAt(level, player, type, pos)) {
                return;
            }
        }
    }

    private static boolean trySpawnAt(ServerLevel level, ServerPlayer player, EntityType<?> type, BlockPos pos) {
        if (!level.isInWorldBounds(pos)) {
            return false;
        }

        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);
        if (!below.isFaceSturdy(level, belowPos, Direction.UP)) {
            return false;
        }

        EntityDimensions dimensions = type.getDimensions();
        double halfHeight = dimensions.height() / 2.0;
        Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + halfHeight, pos.getZ() + 0.5);
        VoxelShape allowedCenters = Shapes.create(AABB.ofSize(center, 1.0, 1.0, 1.0));
        Optional<Vec3> freeCenter = level.findFreePosition(
                null, allowedCenters, center, dimensions.width(), dimensions.height(), dimensions.width());

        if (freeCenter.isEmpty()) {
            return false;
        }

        Vec3 feet = freeCenter.get().subtract(0.0, halfHeight, 0.0);

        if (type.getSpawnAABB(feet.x, feet.y, feet.z).intersects(player.getBoundingBox())) {
            return false;
        }

        Entity entity = type.create(level, EntitySpawnReason.EVENT);
        if (entity == null) {
            return false;
        }

        entity.snapTo(feet.x, feet.y, feet.z, Mth.wrapDegrees(level.getRandom().nextFloat() * 360.0F), 0.0F);
        level.addFreshEntityWithPassengers(entity);
        if (entity instanceof Mob mob) {
            mob.playAmbientSound();
        }

        return true;
    }

    private static EntityType<?> pickMob(ServerLevel level, Random random) {
        Set<EntityType<?>> blacklist = getBlacklist();
        List<EntityType<?>> candidates = new ArrayList<>();

        for (EntityType<?> type : getHostileMobs()) {
            if (!blacklist.contains(type) && type.canSpawn(level)) {
                candidates.add(type);
            }
        }

        return candidates.isEmpty() ? null : candidates.get(random.nextInt(candidates.size()));
    }

    private static List<EntityType<?>> getHostileMobs() {
        if (hostileMobs == null) {
            List<EntityType<?>> mobs = new ArrayList<>();

            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                if (type.getCategory() != MobCategory.MONSTER) {
                    continue;
                }

                mobs.add(type);
            }

            hostileMobs = List.copyOf(mobs);
        }

        return hostileMobs;
    }

    private static Set<EntityType<?>> getBlacklist() {
        List<Identifier> ids = CONFIG.modifiers.spawnerBlacklist;
        if (cachedBlacklistIds == null || !cachedBlacklistIds.equals(ids)) {
            cachedBlacklistIds = ids == null ? List.of() : List.copyOf(ids);

            Set<EntityType<?>> resolved = new HashSet<>();

            for (Identifier id : cachedBlacklistIds) {
                if (id == null) {
                    continue;
                }

                Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
                type.ifPresent(resolved::add);
            }

            cachedBlacklist = Set.copyOf(resolved);
        }

        return cachedBlacklist;
    }
}
