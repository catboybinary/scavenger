package meow.binary.scavenger.data.modifier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;


public final class RandomMobSpawner {
    private static final long INTERVAL_TICKS = 30L * 20L;
    private static final int SPAWN_ATTEMPTS = 16;
    private static final int NEARBY_RADIUS = 4;

    private static final List<EntityType<? extends Mob>> MOBS = List.of(
            EntityTypes.ZOMBIE,
            EntityTypes.SKELETON,
            EntityTypes.CREEPER,
            EntityTypes.SPIDER,
            EntityTypes.CAVE_SPIDER,
            EntityTypes.HUSK,
            EntityTypes.DROWNED,
            EntityTypes.STRAY,
            EntityTypes.WITCH,
            EntityTypes.PILLAGER,
            EntityTypes.VINDICATOR,
            EntityTypes.EVOKER,
            EntityTypes.VEX,
            EntityTypes.SLIME,
            EntityTypes.ENDERMAN,
            EntityTypes.SILVERFISH,
            EntityTypes.ENDERMITE,
            EntityTypes.ZOMBIE_VILLAGER,
            EntityTypes.ZOMBIFIED_PIGLIN,
            EntityTypes.BOGGED,
            EntityTypes.BREEZE
    );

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
        EntityType<? extends Mob> type = MOBS.get(random.nextInt(MOBS.size()));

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

    private static boolean trySpawnAt(ServerLevel level, ServerPlayer player, EntityType<? extends Mob> type, BlockPos pos) {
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

        Mob mob = type.create(level, EntitySpawnReason.EVENT);
        if (mob == null) {
            return false;
        }

        mob.snapTo(feet.x, feet.y, feet.z, Mth.wrapDegrees(level.getRandom().nextFloat() * 360.0F), 0.0F);
        mob.yHeadRot = mob.getYRot();
        mob.yBodyRot = mob.getYRot();
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.EVENT, null);
        level.addFreshEntityWithPassengers(mob);
        mob.playAmbientSound();

        return true;
    }
}
