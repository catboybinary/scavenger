package meow.binary.scavenger.client.screen;

import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.EaseType;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.TransitionType;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.WorldSeedReader;
import meow.binary.scavenger.client.screen.widget.AbstractWheel;
import meow.binary.scavenger.client.screen.widget.AdvancementWheel;
import meow.binary.scavenger.client.screen.widget.ItemWheel;
import meow.binary.scavenger.client.screen.widget.MobWheel;
import meow.binary.scavenger.client.screen.widget.ModifierWheel;
import meow.binary.scavenger.data.ScavengerSavedData;
import meow.binary.scavenger.mixin.CreateWorldScreenAccessor;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ScavengerWorldCreateScreen extends Screen {
    private static final Pattern ATTEMPT_NAME_PATTERN = Pattern.compile("^(.*?)(?: \\(Attempt (\\d+)\\))?$");
    private static boolean creatingVanillaWorld;
    private static PendingRestart pendingRestart;
    public static boolean pendingRunHistory;

    private final CreateWorldScreen createWorldScreen;
    private final Minecraft minecraft;

    private ScavengerSavedData.GameType gameType = ScavengerSavedData.GameType.ITEM;
    private Item chosenItem = Items.AIR;
    private Identifier chosenAdvancement = Identifier.parse("minecraft:story/root");
    private Identifier chosenMob = Identifier.parse("minecraft:pig");

    private Identifier chosenModifier = Modifiers.NONE.getId();
    private final boolean autoCreateOnInit;
    private final ScavengerSavedData.GameType autoCreateGameType;
    private final Identifier autoCreateTarget;
    private final Identifier autoCreateModifier;
    private final String autoCreateWorldName;

    private Tween widgetTween = Tween.create();

    private AbstractWheel firstWheel;
    private ModifierWheel modifierWheel;
    private WheelStage stage = WheelStage.CHOOSE_WHEEL;

    public final Random random;

    public Button nextWidget;
    public Button createWidget;
    public Button manualWidget;
    public Button itemWheelButton;
    public Button advancementWheelButton;
    public Button mobWheelButton;

    private enum WheelStage {
        CHOOSE_WHEEL,
        FIRST_WHEEL,
        MODIFIER_WHEEL
    }

    public ScavengerWorldCreateScreen(CreateWorldScreen createWorldScreen, Minecraft minecraft) {
        this(createWorldScreen, minecraft, ScavengerSavedData.GameType.ITEM, null, Modifiers.NONE.getId(), null, false);
    }

    public ScavengerWorldCreateScreen(CreateWorldScreen createWorldScreen, Minecraft minecraft,
                                      ScavengerSavedData.GameType autoCreateGameType, Identifier autoCreateTarget,
                                      Identifier autoCreateModifier, String autoCreateWorldName, boolean autoCreateOnInit) {
        super(Component.empty());
        this.createWorldScreen = createWorldScreen;
        this.minecraft = minecraft;
        this.autoCreateOnInit = autoCreateOnInit;
        this.autoCreateGameType = autoCreateGameType == null ? ScavengerSavedData.GameType.ITEM : autoCreateGameType;
        this.autoCreateTarget = autoCreateTarget;
        this.autoCreateModifier = autoCreateModifier;
        this.autoCreateWorldName = autoCreateWorldName;
        this.random = new Random(createWorldScreen.getUiState().getSettings().options().seed());

        modifierWheel = new ModifierWheel(this.width/2-100, this.height/2-88, 200, 176, this);

        itemWheelButton = Button.builder(Component.translatable("scavenger.wheel.item"), button -> this.chooseFirstWheel(ScavengerSavedData.GameType.ITEM))
                .size(120, 20)
                .build();

        advancementWheelButton = Button.builder(Component.translatable("scavenger.wheel.advancement"), button -> this.chooseFirstWheel(ScavengerSavedData.GameType.ADVANCEMENT))
                .size(120, 20)
                .build();

        mobWheelButton = Button.builder(Component.translatable("scavenger.wheel.mob"), button -> this.chooseFirstWheel(ScavengerSavedData.GameType.MOB))
                .size(120, 20)
                .build();

        boolean skip = Scavenger.CONFIG.gameplay.skipModifierWheel;

        nextWidget = Button.builder(skip ? Component.translatable("scavenger.create") : Component.translatable("scavenger.next_widget"), button -> {
                    this.hideFirstWheelReveal();

                    if (skip) {
                        this.createWorld();
                        return;
                    }

                    button.active = false;

                    widgetTween.kill();
                    widgetTween = Tween.create();
                    widgetTween.setTransitionType(TransitionType.CUBIC);
                    widgetTween.tweenMethod(firstWheel::setyOffset, 0f, this.height+0f, 0.66).setEaseType(EaseType.EASE_IN);
                    widgetTween.tweenRunnable(() -> {
                        modifierWheel.refreshModifiers();
                        if (modifierWheel.getModifierCount() < 2) {
                            this.createWorld(this.chosenItem, modifierWheel.getSingleModifierOrNone());
                            return;
                        }

                        this.removeWidget(firstWheel);
                        firstWheel = null;
                        stage = WheelStage.MODIFIER_WHEEL;

                        modifierWheel.setyOffset(this.height/2f+72);
                        this.rebuildWidgets();
                    });
                    widgetTween.tweenMethod(modifierWheel::setyOffset, this.height/2+72f, 0f, 0.66).setEaseType(EaseType.EASE_OUT);
                    widgetTween.start();
                })
                .size(80,20)
                .build();

        createWidget = Button.builder(Component.translatable("scavenger.create"), button -> this.createWorld())
                .size(80,20)
                .build();

        manualWidget = Button.builder(Component.translatable("scavenger.manual_selection"), button -> {
                            this.hideFirstWheelReveal();
                            this.minecraft.gui.setScreen(new ManualSelectionScreen(this));
                        }
                )
                .size(80, 20)
                .build();

        nextWidget.active = false;
        createWidget.active = false;
    }

    @Override
    public void tick() {
        if (firstWheel != null) {
            firstWheel.tick();
        }
    }

    @Override
    protected void init() {
        int btnsCenterX = this.width / 2 + Scavenger.CONFIG.misc.menuButtonsXOffset;

        switch (stage) {
            case CHOOSE_WHEEL -> {
                int buttonWidth = 120;
                int buttonHeight = 20;
                int gap = 8;
                int x = (this.width - buttonWidth) / 2;
                int totalHeight = buttonHeight * 3 + gap * 2;
                int startY = (this.height - totalHeight) / 2;
                itemWheelButton.setPosition(x, startY);
                advancementWheelButton.setPosition(x, startY + buttonHeight + gap);
                mobWheelButton.setPosition(x, startY + (buttonHeight + gap) * 2);
                this.addRenderableWidget(itemWheelButton);
                this.addRenderableWidget(advancementWheelButton);
                this.addRenderableWidget(mobWheelButton);
            }
            case FIRST_WHEEL -> {
                centerFirstWheel();
                this.addRenderableWidget(firstWheel);
                nextWidget.setPosition(btnsCenterX + 2, this.height - 24);
                this.addRenderableWidget(nextWidget);
            }
            case MODIFIER_WHEEL -> {
                modifierWheel.setPosition(this.width / 2 - 100, this.height / 2 - 88);
                this.addRenderableWidget(modifierWheel);
                createWidget.setPosition(btnsCenterX + 2, this.height - 24);
                this.addRenderableWidget(createWidget);
            }
        }

        if (stage != WheelStage.CHOOSE_WHEEL) {
            manualWidget.setPosition(btnsCenterX - 82, this.height - 24);
            this.addRenderableWidget(manualWidget);
        }

        if (autoCreateOnInit) {
            if (autoCreateWorldName != null && !autoCreateWorldName.isBlank()) {
                this.createWorldScreen.getUiState().setName(autoCreateWorldName);
            }
            this.gameType = this.autoCreateGameType;
            if (this.autoCreateTarget != null) {
                switch (this.autoCreateGameType) {
                    case ITEM -> this.chosenItem = BuiltInRegistries.ITEM.getValue(this.autoCreateTarget);
                    case MOB -> this.chosenMob = this.autoCreateTarget;
                    case ADVANCEMENT -> this.chosenAdvancement = this.autoCreateTarget;
                }
            }
            this.chosenModifier = this.autoCreateModifier;
            this.minecraft.submit(() -> this.createWorld());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        Component debugInfo = switch (gameType) {
            case ITEM -> {
                if (Scavenger.CONFIG.misc.displayDebugSelectedItem) {
                    yield chosenItem.getDefaultInstance().getHoverName();
                }
                yield null;
            }
            case MOB -> {
                if (Scavenger.CONFIG.misc.displayDebugSelectedMob) {
                    yield BuiltInRegistries.ENTITY_TYPE.getValue(chosenMob).getDescription();
                }
                yield null;
            }
            case ADVANCEMENT -> {
                if (Scavenger.CONFIG.misc.displayDebugSelectedAdvancement) {
                    yield Scavenger.CACHED_ADVANCEMENTS.get(chosenAdvancement).name();
                }
                yield null;
            }
            case null, default -> null;
        };

        if (debugInfo != null) {
            List<FormattedCharSequence> lines = font.split(debugInfo, 200);
            int y = 4;
            for (FormattedCharSequence line : lines) {
                graphics.text(font, line, 4, y, 0xffffffff, true);
                y+=font.lineHeight;
            }
        }
    }

    private void chooseFirstWheel(ScavengerSavedData.GameType type) {
        if (stage != WheelStage.CHOOSE_WHEEL) {
            return;
        }

        firstWheel = switch (type) {
            case ITEM -> new ItemWheel(0, 0, 210, 210, this);
            case ADVANCEMENT -> new AdvancementWheel(0, 0, this);
            case MOB -> new MobWheel(0, 0, this);
        };
        this.gameType = type;

        stage = WheelStage.FIRST_WHEEL;

        centerFirstWheel();
        this.rebuildWidgets();
    }

    private void centerFirstWheel() {
        if (firstWheel == null) {
            return;
        }

        firstWheel.setPosition(
                (this.width - firstWheel.getWidth()) / 2,
                (this.height - firstWheel.getHeight()) / 2
        );
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        boolean handled = super.mouseClicked(event, isDoubleClick);
        if (handled || event.button() != 0 || !Scavenger.CONFIG.wheels.clickAnywhereToSpin) {
            return handled;
        }

        return switch (stage) {
            case FIRST_WHEEL -> firstWheel != null && firstWheel.trySpin();
            case MODIFIER_WHEEL -> modifierWheel.trySpin();
            case CHOOSE_WHEEL -> false;
        };
    }

    public void setChosenItem(Item item) {
        this.chosenItem = item;
        this.setFirstWheelReady(!chosenItem.equals(Items.AIR));
    }

    public void setChosenMob(Identifier mob) {
        this.chosenMob = mob;
        this.setFirstWheelReady(mob != null);
    }

    public void setChosenAdvancement(Identifier advancement) {
        this.chosenAdvancement = advancement;
        this.setFirstWheelReady(advancement != null);
    }

    public void setFirstWheelReady(boolean ready) {
        nextWidget.active = ready;
    }

    public void setChosenModifier(Identifier modifier) {
        this.chosenModifier = modifier;
        createWidget.active = true;
    }

    public Item getChosenItem() {
        return this.chosenItem;
    }

    public Identifier getChosenMob() {
        return this.chosenMob;
    }

    public Identifier getChosenAdvancement() {
        return this.chosenAdvancement;
    }

    public ScavengerSavedData.GameType getGameType() {
        return this.gameType;
    }

    public Identifier getChosenModifier() {
        return this.chosenModifier;
    }

    public Collection<AdvancementHolder> getAvailableAdvancements() {
        WorldCreationContext settings = this.createWorldScreen.getUiState().getSettings();
        return settings.dataPackResources().getAdvancements().getAllAdvancements();
    }

    private void hideFirstWheelReveal() {
        if (firstWheel != null) {
            firstWheel.hideReveal();
        }
    }

    @Override
    public void onClose() {
        this.hideFirstWheelReveal();
        super.onClose();
    }

    public void createWorld() {
        this.createWorld(this.chosenItem, this.chosenModifier);
    }

    public void createWorld(Item item, Identifier modifier) {
        this.chosenItem = item;
        this.chosenModifier = modifier;

        Scavenger.TEMP_DATA.gameType = this.gameType;
        Scavenger.TEMP_DATA.item = item;
        Scavenger.TEMP_DATA.mob = this.chosenMob;
        Scavenger.TEMP_DATA.advancement = this.chosenAdvancement;
        Scavenger.TEMP_DATA.modifier = modifier;

        if (modifier.equals(Modifiers.DEJAVU.getId())) {
            applyLastWorldSeed();
        } else if (modifier.equals(Modifiers.LARGE_BIOMES.getId())) {
            applyWorldPreset(WorldPresets.LARGE_BIOMES);
        } else if (modifier.equals(Modifiers.AMPLIFIED.getId())) {
            applyWorldPreset(WorldPresets.AMPLIFIED);
        }

        creatingVanillaWorld = true;
        try {
            ((CreateWorldScreenAccessor) this.createWorldScreen).scavenger$onCreate();
        } finally {
            creatingVanillaWorld = false;
        }
    }

    public void createWorld(Item item, Identifier mob, Identifier advancement, Identifier modifier) {
        if (mob != null) {
            this.chosenMob = mob;
        }
        if (advancement != null) {
            this.chosenAdvancement = advancement;
        }
        this.createWorld(item, modifier);
    }

    public static boolean isCreatingVanillaWorld() {
        return creatingVanillaWorld;
    }

    public static void queueRestart(Minecraft minecraft, ScavengerSavedData.GameType gameType, Identifier targetId, Identifier modifier) {
        boolean hardcore = minecraft.getSingleplayerServer() != null && minecraft.getSingleplayerServer().isHardcore();
        pendingRestart = new PendingRestart(gameType, targetId, modifier, getRestartWorldName(minecraft), hardcore);
    }

    public static void launchPendingRestart(Minecraft minecraft) {
        if (pendingRestart == null) {
            return;
        }

        CreateWorldScreen.openFresh(minecraft, () -> minecraft.gui.setScreen(new TitleScreen()));
    }

    public static boolean hasPendingRestart() {
        return pendingRestart != null;
    }

    public static PendingRestart consumePendingRestart() {
        PendingRestart restart = pendingRestart;
        pendingRestart = null;
        return restart;
    }

    private static String getRestartWorldName(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return null;
        }

        return nextAttemptName(server.getWorldData().getLevelName());
    }

    private static String nextAttemptName(String currentName) {
        if (currentName == null || currentName.isBlank()) {
            return null;
        }

        Matcher matcher = ATTEMPT_NAME_PATTERN.matcher(currentName.trim());
        if (!matcher.matches()) {
            return currentName + " (Attempt 2)";
        }

        String baseName = matcher.group(1).trim();
        String attemptGroup = matcher.group(2);
        int nextAttempt = attemptGroup == null ? 2 : Integer.parseInt(attemptGroup) + 1;
        return baseName + " (Attempt " + nextAttempt + ")";
    }

    private void applyLastWorldSeed() {
        OptionalLong seed = getLastWorldSeed(this.minecraft, this.gameType);
        if (seed.isPresent()) {
            WorldCreationUiState uiState = this.createWorldScreen.getUiState();
            uiState.setSeed(Long.toString(seed.getAsLong()));
        }
    }

    private void applyWorldPreset(ResourceKey<WorldPreset> presetKey) {
        WorldCreationUiState uiState = this.createWorldScreen.getUiState();
        HolderLookup.RegistryLookup<WorldPreset> presets = uiState.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET);
        Optional<Holder.Reference<WorldPreset>> preset = presets.get(presetKey);
        preset.ifPresent(holder -> uiState.setWorldType(new WorldCreationUiState.WorldTypeEntry(holder)));
    }

    private static OptionalLong getLastWorldSeed(Minecraft minecraft, ScavengerSavedData.GameType gameType) {
        LevelStorageSource levelSource = minecraft.getLevelSource();
        try {
            List<LevelSummary> summaries = levelSource.loadLevelSummaries(levelSource.findLevelCandidates()).join();
            Optional<LevelSummary> lastWorld = summaries.stream()
                    .filter(summary -> readWorldGameType(levelSource.getLevelPath(summary.getLevelId()))
                            .filter(type -> type == gameType)
                            .isPresent())
                    .max(Comparator.comparingLong(LevelSummary::getLastPlayed));

            if (lastWorld.isPresent()) {
                Path levelDataPath = levelSource.getLevelPath(lastWorld.get().getLevelId()).resolve(LevelResource.DATA.id()).resolve("minecraft/world_gen_settings.dat");
                OptionalLong seed = WorldSeedReader.readSeed(levelDataPath);
                if (seed.isPresent()) {
                    return seed;
                }
            }
        } catch (Exception ignored) {
            return getLastWorldSeedFromSaveFolder(levelSource.getBaseDir(), gameType);
        }

        return getLastWorldSeedFromSaveFolder(levelSource.getBaseDir(), gameType);
    }

    private static OptionalLong getLastWorldSeedFromSaveFolder(Path savesFolder, ScavengerSavedData.GameType gameType) {
        try (var paths = Files.list(savesFolder)) {
            Optional<Path> latestSeedFile = paths
                    .filter(Files::isDirectory)
                    .filter(path -> readWorldGameType(path)
                            .filter(type -> type == gameType)
                            .isPresent())
                    .map(path -> path.resolve(LevelResource.DATA.id()).resolve("minecraft/world_gen_settings.dat"))
                    .filter(Files::isRegularFile)
                    .max(Comparator.comparingLong(ScavengerWorldCreateScreen::getLastModifiedTime));

            if (latestSeedFile.isEmpty()) {
                return OptionalLong.empty();
            }

            return WorldSeedReader.readSeed(latestSeedFile.get());
        } catch (Exception ignored) {
            return OptionalLong.empty();
        }
    }

    private static Optional<ScavengerSavedData.GameType> readWorldGameType(Path worldPath) {
        Path dataDir = worldPath.resolve(LevelResource.DATA.id());
        Optional<ScavengerSavedData> data = ScavengerSavedData.readFromDisk(
                dataDir.resolve(Scavenger.MOD_ID).resolve("scavenger_data.dat"));
        if (data.isEmpty()) {
            data = ScavengerSavedData.readFromDisk(dataDir.resolve("scavenger_data.dat"));
        }
        return data.map(ScavengerSavedData::getGameType);
    }

    private static long getLastModifiedTime(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException exception) {
            return Long.MIN_VALUE;
        }
    }

    public record PendingRestart(ScavengerSavedData.GameType gameType, Identifier targetId, Identifier modifier,
                                 String worldName, boolean hardcore) {
    }
}
