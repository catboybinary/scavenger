package meow.binary.scavenger.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.data.modifier.ScavengerModifier;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class ScavengerSavedData extends SavedData {
    private static final String DATA_NAME = "scavenger_data";
    private static final int CURRENT_DATA_VERSION = 1;

    private static final List<PreLoadMigration> PRE_LOAD_MIGRATIONS = List.of(
            ScavengerSavedData::migrate_v0_to_v1
    );

    public static final Codec<ScavengerSavedData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.optionalFieldOf("dataVersion", 0).forGetter(ScavengerSavedData::getDataVersion),
                    GameType.CODEC.optionalFieldOf("gameType", GameType.ITEM).forGetter(ScavengerSavedData::getGameType),
                    Identifier.CODEC.optionalFieldOf("itemId").forGetter(data -> data.serializedTargetId(GameType.ITEM)),
                    Identifier.CODEC.optionalFieldOf("mobId").forGetter(data -> data.serializedTargetId(GameType.MOB)),
                    Identifier.CODEC.optionalFieldOf("advancementId").forGetter(data -> data.serializedTargetId(GameType.ADVANCEMENT)),
                    Identifier.CODEC.fieldOf("modifier").forGetter(ScavengerSavedData::getModifierId),
                    Codec.BOOL.fieldOf("hasWon").forGetter(ScavengerSavedData::hasWon),
                    Codec.LONG.fieldOf("winTimestamp").forGetter(ScavengerSavedData::getWinTimestamp)
            ).apply(instance, ScavengerSavedData::fromCodec));

    public static final SavedDataType<ScavengerSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, DATA_NAME),
            ScavengerSavedData::new,
            CODEC,
            DataFixTypes.LEVEL
    );

    private static ScavengerSavedData fromCodec(int dataVersion, GameType gameType,
                                                Optional<Identifier> itemId, Optional<Identifier> mobId,
                                                Optional<Identifier> advancementId, Identifier modifierId,
                                                boolean hasWon, long winTimestamp) {
        Optional<Identifier> target = switch (gameType) {
            case ITEM -> itemId.or(() -> mobId).or(() -> advancementId);
            case MOB -> mobId.or(() -> itemId).or(() -> advancementId);
            case ADVANCEMENT -> advancementId.or(() -> itemId).or(() -> mobId);
        };

        var data = new ScavengerSavedData(gameType, target.orElseGet(() -> defaultTargetId(gameType)), modifierId, hasWon, winTimestamp);
        data.dataVersion = dataVersion;
        return data;
    }

    private static Identifier defaultTargetId(GameType gameType) {
        return switch (gameType) {
            case ITEM -> BuiltInRegistries.ITEM.getKey(Items.AIR);
            case MOB -> Identifier.parse("minecraft:pig");
            case ADVANCEMENT -> Identifier.parse("minecraft:story/root");
        };
    }

    public int getDataVersion() {
        return dataVersion;
    }

    public GameType getGameType() {
        return gameType;
    }

    public void setGameType(GameType gameType) {
        this.gameType = gameType;

        this.setDirty();
    }

    public Identifier getTargetId() {
        return targetId;
    }

    public void setTargetId(Identifier targetId) {
        this.targetId = targetId;

        this.setDirty();
    }

    public void setTarget(GameType gameType, Identifier targetId) {
        this.gameType = gameType;
        this.targetId = targetId;

        this.setDirty();
    }

    /**
     * @deprecated use {@link #getTargetId()} instead, this is the target for the current game type.
     */
    @Deprecated
    public Identifier getItemId() {
        return targetId;
    }

    public Item getItem() {
        return gameType == GameType.ITEM ? BuiltInRegistries.ITEM.getValue(targetId) : Items.AIR;
    }

    public void setItem(Item item) {
        this.gameType = GameType.ITEM;
        this.targetId = BuiltInRegistries.ITEM.getKey(item);

        this.setDirty();
    }

    public long getWinTimestamp() {
        return winTimestamp;
    }

    public void setWinTimestamp(long winTimestamp) {
        this.winTimestamp = winTimestamp;
        this.setDirty();
    }

    public Identifier getModifierId() {
        return modifierId;
    }

    public ScavengerModifier getModifier() {
        return Modifiers.get(modifierId);
    }

    public void setModifierId(Identifier modifierId) {
        this.modifierId = modifierId;

        this.setDirty();
    }

    public boolean hasWon() {
        return hasWon;
    }

    public void win(long winTimestamp) {
        this.hasWon = true;
        this.setWinTimestamp(winTimestamp);
        this.setDirty();
    }

    private Optional<Identifier> serializedTargetId(GameType type) {
        return this.gameType == type ? Optional.of(this.targetId) : Optional.empty();
    }

    private int dataVersion;
    private GameType gameType = GameType.ITEM;
    private Identifier targetId;
    private Identifier modifierId;
    private boolean hasWon;
    private long winTimestamp;

    private ScavengerSavedData(GameType gameType, Identifier targetId, Identifier modifierId, boolean hasWon, long winTimestamp) {
        this.gameType = gameType;
        this.targetId = targetId;
        this.modifierId = modifierId;
        this.hasWon = hasWon;
        this.winTimestamp = winTimestamp;

        this.setDirty();
    }

    public ScavengerSavedData() {
        this.dataVersion = CURRENT_DATA_VERSION;
        this.gameType = Scavenger.TEMP_DATA.gameType;
        this.targetId = switch (this.gameType) {
            case ITEM -> BuiltInRegistries.ITEM.getKey(Scavenger.TEMP_DATA.item);
            case MOB -> Scavenger.TEMP_DATA.mob;
            case ADVANCEMENT -> Scavenger.TEMP_DATA.advancement;
        };
        this.modifierId = Scavenger.TEMP_DATA.modifier;
        this.hasWon = false;

        Scavenger.TEMP_DATA.reset();

        this.setDirty();
    }

    public static ScavengerSavedData get(MinecraftServer server) {
        applyPreLoadMigrations(server);
        ScavengerSavedData data = server.getDataStorage().computeIfAbsent(TYPE);
        data.applyDataMigrations(server);
        return data;
    }

    private static void applyPreLoadMigrations(MinecraftServer server) {
        for (var migration : PRE_LOAD_MIGRATIONS) {
            migration.apply(server);
        }
    }

    private void applyDataMigrations(MinecraftServer server) {
        if (dataVersion >= CURRENT_DATA_VERSION) return;
        while (dataVersion < CURRENT_DATA_VERSION) {
            applyDataMigration(dataVersion, server);
            dataVersion++;
        }
        this.setDirty();
    }

    private void applyDataMigration(int fromVersion, MinecraftServer server) {
        // Add future data migrations here keyed by fromVersion
    }

    private static void migrate_v0_to_v1(MinecraftServer server) {
        Path oldFile = server.getWorldPath(LevelResource.ROOT).resolve("data/scavenger_data.dat");
        Path newDir = server.getWorldPath(LevelResource.DATA).resolve(Scavenger.MOD_ID);
        Path newFile = newDir.resolve("scavenger_data.dat");

        if (!Files.exists(oldFile)) {
            return;
        }

        try {
            Files.createDirectories(newDir);
            Files.move(oldFile, newFile);
        } catch (IOException ignored) {
        }
    }

    @FunctionalInterface
    private interface PreLoadMigration {
        void apply(MinecraftServer server);
    }

    public enum GameType implements StringRepresentable {
        ITEM("item"),
        MOB("mob"),
        ADVANCEMENT("advancement");

        public static final Codec<GameType> CODEC = StringRepresentable.fromEnum(GameType::values);

        private final String name;

        GameType(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public static GameType byName(String name) {
            for (GameType type : values()) {
                if (type.name.equals(name)) {
                    return type;
                }
            }

            return ITEM;
        }
    }

    public static Optional<ScavengerSavedData> readFromDisk(Path path) {
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }

        try {
            CompoundTag root = NbtIo.readCompressed(path, NbtAccounter.uncompressedQuota());
            CompoundTag data = root.getCompound("data").orElse(root);
            GameType gameType = data.getString("gameType").map(GameType::byName).orElse(GameType.ITEM);
            Optional<Identifier> itemId = data.getString("itemId").map(Identifier::tryParse);
            Optional<Identifier> mobId = data.getString("mobId").map(Identifier::tryParse);
            Optional<Identifier> advancementId = data.getString("advancementId").map(Identifier::tryParse);
            Optional<Identifier> modifierId = data.getString("modifier").map(Identifier::tryParse);

            Optional<Identifier> target = switch (gameType) {
                case ITEM -> itemId;
                case MOB -> mobId;
                case ADVANCEMENT -> advancementId;
            };

            if (target.isEmpty() || modifierId.isEmpty()) {
                return Optional.empty();
            }

            boolean hasWon = data.getBooleanOr("hasWon", false);
            long winTimestamp = data.getLongOr("winTimestamp", 0L);

            return Optional.of(new ScavengerSavedData(gameType, target.get(), modifierId.get(), hasWon, winTimestamp));
        } catch (IOException exception) {
            return Optional.empty();
        }
    }

    public boolean isEmpty() {
        return this.modifierId.equals(Modifiers.NONE.getId())
                && this.gameType == GameType.ITEM
                && this.targetId.equals(BuiltInRegistries.ITEM.getKey(Items.AIR));
    }
}
