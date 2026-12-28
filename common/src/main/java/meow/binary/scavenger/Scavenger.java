package meow.binary.scavenger;

import it.hurts.shatterbyte.shatterlib.module.config.ConfigManager;
import it.hurts.shatterbyte.shatterlib.module.network.ShatterLibNetwork;
import it.hurts.shatterbyte.shatterlib.platform.ShatterLibServices;
import meow.binary.scavenger.client.Config;
import meow.binary.scavenger.mixin.ServerLevelAccessor;
import meow.binary.scavenger.data.AdvancementEntry;
import meow.binary.scavenger.data.ScavengerSavedData;
import meow.binary.scavenger.data.modifier.ModifierState;
import meow.binary.scavenger.data.modifier.ScavengerModifier;
import meow.binary.scavenger.network.SyncRunRecordPacket;
import meow.binary.scavenger.network.SyncScavengerDataPacket;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;
import java.util.*;

public final class Scavenger {
    public static final Config CONFIG = new Config();
    public static final TemporaryData TEMP_DATA = new TemporaryData();
    public static final String MOD_ID = "scavenger";

    public static final Player.BedSleepingProblem INSOMNIA_PROBLEM = new Player.BedSleepingProblem(Component.translatable("scavenger.insomnia"));

    public static final TagKey<Item> VEGETARIAN_FOOD = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "vegetarian_food"));
    public static final TagKey<Item> UNROLLABLE_BY_DEFAULT = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "unrollable_by_default"));

    public static Map<Identifier, AdvancementEntry> CACHED_ADVANCEMENTS = new HashMap<>();

    public static void init() {
        ConfigManager.register(MOD_ID, CONFIG);
        CONFIG.load(ShatterLibServices.platform().getConfigDirectory());
        ShatterLibNetwork.registerS2CPayloadType(SyncScavengerDataPacket.TYPE, SyncScavengerDataPacket.STREAM_CODEC);
        ShatterLibNetwork.registerS2CPayloadType(SyncRunRecordPacket.TYPE, SyncRunRecordPacket.STREAM_CODEC);
    }

    public static void onPlayerTick(ServerPlayer serverPlayer) {
        MinecraftServer server = ((ServerLevelAccessor) serverPlayer.level()).scavenger$getServer();
        ScavengerSavedData data = ScavengerSavedData.get(server);
        refreshSingularityState(data);
        if (data.isEmpty()) {
            return;
        }

        ScavengerModifier modifier = data.getModifier();

        if (!data.hasWon()) {
            checkWinCondition(serverPlayer, data);
        }

        if (modifier.hasPlayerTick()) {
            modifier.playerTick(serverPlayer);
        }
    }

    public static void onPlayerJoin(ServerPlayer serverPlayer) {
        MinecraftServer server = ((ServerLevelAccessor) serverPlayer.level()).scavenger$getServer();
        ScavengerSavedData data = ScavengerSavedData.get(server);
        refreshSingularityState(data);
        if (data.isEmpty()) return;
        SyncScavengerDataPacket packet = new SyncScavengerDataPacket(data.getGameType(), data.getTargetId(), data.getModifierId(), data.getWinTimestamp(), false, serverPlayer.level().getSeed(), resolveAdvancement(server, data), countAvailableAdvancements(server));
        ShatterLibNetwork.sendToPlayer(serverPlayer, packet);
    }

    public static void onServerLevelLoad(ServerLevel level) {
        ScavengerSavedData data = ScavengerSavedData.get(((ServerLevelAccessor) level).scavenger$getServer());
        refreshSingularityState(data);
        if (data.isEmpty()) {
            return;
        }

        ScavengerModifier modifier = data.getModifier();

        if (modifier.hasWorldStart()) {
            modifier.onWorldStart(level);
        }
    }

    private static AdvancementEntry resolveAdvancement(MinecraftServer server, ScavengerSavedData data) {
        Identifier targetId = data.getTargetId();
        if (data.getGameType() != ScavengerSavedData.GameType.ADVANCEMENT) {
            return new AdvancementEntry(targetId, AdvancementType.TASK, Component.empty(), Component.empty(), ItemStack.EMPTY);
        }

        AdvancementHolder holder = server.getAdvancements().get(targetId);
        DisplayInfo display = holder == null ? null : holder.value().display().orElse(null);
        if (display == null) {
            return new AdvancementEntry(targetId, AdvancementType.TASK, Component.literal(targetId.toString()), Component.empty(), ItemStack.EMPTY);
        }

        return new AdvancementEntry(targetId, display.type(), display.title(), display.description(), display.icon().create());
    }

    private static int countAvailableAdvancements(MinecraftServer server) {
        return (int) server.getAdvancements().getAllAdvancements().stream()
                .filter(holder -> CONFIG.gameplay.isAdvancementAllowed(holder.id()))
                .filter(holder -> holder.value().display().isPresent())
                .count();
    }

    private static void refreshSingularityState(ScavengerSavedData data) {
        ModifierState.setSingularityActive(!data.isEmpty() && data.getModifierId().equals(Modifiers.SINGULARITY.getId()));
    }

    private static void checkWinCondition(ServerPlayer player, ScavengerSavedData data) {
        ServerLevel level = player.level();
        int count = getItemCount(data.getModifierId());

        boolean hasWon = switch (data.getGameType()) {
            case ITEM -> {
                boolean hasItem = player.getInventory().countItem(data.getItem()) >= count;
                yield hasItem && (!data.getModifierId().equals(Modifiers.FINALIST.getId()) || hasKilledDragon(player));
            }
            case MOB -> player.getStats().getValue(Stats.ENTITY_KILLED, BuiltInRegistries.ENTITY_TYPE.getValue(data.getTargetId())) >= count;
            case ADVANCEMENT -> {
                AdvancementHolder advancementHolder = level.getServer().getAdvancements().get(data.getTargetId());
                if (advancementHolder == null) {
                    yield false;
                }

                yield player.getAdvancements().getOrStartProgress(advancementHolder).isDone();
            }
        };

        if (!hasWon) {
            return;
        }

        data.win(player.level().getGameTime());
        MinecraftServer server = player.level().getServer();
        SyncScavengerDataPacket packet = new SyncScavengerDataPacket(data.getGameType(), data.getTargetId(), data.getModifierId(), data.getWinTimestamp(), true, player.level().getSeed(), resolveAdvancement(server, data), countAvailableAdvancements(server));
        server.saveEverything(true, false, false);

        Collection<ServerPlayer> players = server.getPlayerList().getPlayers();
        ShatterLibNetwork.sendToPlayers(players, packet);

        SyncRunRecordPacket recordPacket = new SyncRunRecordPacket(
                server.getWorldPath(LevelResource.LEVEL_DATA_FILE).getParent().getFileName().toString(),
                data.getGameType(),
                data.getTargetId(),
                data.getModifierId(),
                data.getWinTimestamp(),
                Optional.of(player.level().getSeed()),
                players.size() > 1
        );
        ShatterLibNetwork.sendToPlayers(players, recordPacket);
    }

    private static boolean hasKilledDragon(ServerPlayer player) {
        MinecraftServer server =  player.level().getServer();
        ServerLevel end = server.getLevel(Level.END);
        EnderDragonFight fight = null;

        if (end != null) {
            fight = end.getDragonFight();
        }

        if (fight == null) {
            return false;
        }

        return fight.hasPreviouslyKilledDragon();
    }

    public static int getItemCount(Identifier modifier) {
        int itemCount = 1;
        if (modifier.equals(Modifiers.TWICE.getId())) itemCount = 2;
        else if (modifier.equals(Modifiers.THRICE.getId())) itemCount = 3;

        return itemCount;
    }

    public static boolean isSlotBlocked(int index, Level level) {
        if (Modifiers.isActive(Modifiers.HOLEY_POCKETS, level) && index > 8 && index < 36) {
            return true;
        }

        return false;
    }

    public static SimpleSoundInstance forUI(SoundEvent sound, float pitch, float volume) {
        return new SimpleSoundInstance(sound.location(), SoundSource.UI, volume, pitch, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0.0F, 0.0F, 0.0F, true);
    }

    public static void saveConfig() {
        CONFIG.save(ShatterLibServices.platform().getConfigDirectory());
    }
}
