package meow.binary.scavenger.client.screen;

import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.ClientScavengerData;
import meow.binary.scavenger.client.RunHistory;
import meow.binary.scavenger.client.RunRecord;
import meow.binary.scavenger.client.TargetDisplayResolver;
import meow.binary.scavenger.client.screen.widget.MobWheel;
import meow.binary.scavenger.client.screen.widget.RunRecordWidget;
import meow.binary.scavenger.data.ScavengerSavedData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RunHistoryScreen extends Screen {
    private static final int PANEL_WIDTH = 228;
    private static final int COLUMN_WIDTH = 96;
    private static final int TOP_PADDING = 48;
    private static final int HEADER_HEIGHT = 12;
    private static final int ROW_HEIGHT = 32;
    private static final int ROW_GAP = 4;
    private static final int BOTTOM_PADDING = 36;
    private static final int COLUMN_GAP = 24;

    private final Screen parent;
    private final List<RunRecordWidget> bestWidgets = new ArrayList<>();
    private final List<RunRecordWidget> worstWidgets = new ArrayList<>();
    private ScavengerSavedData.GameType category = ScavengerSavedData.GameType.ITEM;
    private int itemsFound;
    private int itemsTotal = 0;

    private int panelX;
    private int panelY;
    private int panelHeight;
    private boolean empty;

    public RunHistoryScreen(Screen parent) {
        this(parent, ScavengerSavedData.GameType.ITEM);
    }

    public RunHistoryScreen(Screen parent, ScavengerSavedData.GameType category) {
        super(Component.translatable("scavenger.run_history"));
        this.parent = parent;
        this.category = category;
        this.rebuild();
    }

    public void rebuild() {
        bestWidgets.clear();
        worstWidgets.clear();
        List<RunRecord> sorted = new ArrayList<>(RunHistory.scanAndMerge());
        sorted.removeIf(record -> record.gameType() != category);
        sorted.sort(Comparator.comparingDouble(RunRecord::totalSeconds));

        this.empty = sorted.isEmpty();
        this.itemsFound = 0;
        this.itemsTotal = 0;

        Set<Item> configuredItems = category == ScavengerSavedData.GameType.ITEM
                ? configuredRollableItems()
                : Set.of();
        Set<Identifier> uniqueTargets = new HashSet<>();
        for (RunRecord record : sorted) {
            uniqueTargets.add(record.itemId());
        }

        this.itemsFound = uniqueTargets.size();

        this.itemsTotal = switch (category) {
            case ITEM -> {
                if (Minecraft.getInstance().level == null) {
                    yield 0;
                }
                try {
                    yield countRollableItems(configuredItems, uniqueTargets);
                } catch (Exception exception) {
                    yield 0;
                }
            }
            case MOB -> countRollableMobs(uniqueTargets);
            case ADVANCEMENT -> countRollableAdvancements(uniqueTargets);
        };

        int total = sorted.size();
        if (total == 0) {
            return;
        }

        List<RunRecord> best = new ArrayList<>(sorted.subList(0, Math.min(5, total)));
        List<RunRecord> worstSlice;
        if (total <= 5) {
            worstSlice = List.of();
        } else {
            int worstStart = Math.max(total - 5, 0);
            worstSlice = new ArrayList<>(sorted.subList(worstStart, total));
            Collections.reverse(worstSlice);
        }

        for (int i = 0; i < best.size(); i++) {
            RunRecordWidget widget = RunRecordWidget.from(best.get(i), 0, 0, COLUMN_WIDTH, ROW_HEIGHT, false, i);
            widget.startAnimation(i);
            bestWidgets.add(widget);
        }

        for (int i = 0; i < worstSlice.size(); i++) {
            RunRecordWidget widget = RunRecordWidget.from(worstSlice.get(i), 0, 0, COLUMN_WIDTH, ROW_HEIGHT, true, i);
            widget.startAnimation(i);
            worstWidgets.add(widget);
        }
    }

    @Override
    protected void init() {
        int maxRows = Math.max(bestWidgets.size(), worstWidgets.size());
        int rowStep = ROW_HEIGHT + ROW_GAP;
        int contentHeight = empty ? ROW_HEIGHT : HEADER_HEIGHT + maxRows * rowStep - ROW_GAP;

        panelHeight = TOP_PADDING + contentHeight + BOTTOM_PADDING;
        panelX = this.width / 2 - PANEL_WIDTH / 2;
        panelY = this.height / 2 - panelHeight / 2;

        int bestColX = panelX + 6;
        int worstColX = panelX + 6 + COLUMN_WIDTH + COLUMN_GAP;
        int rowsY = panelY + TOP_PADDING + HEADER_HEIGHT;

        this.addRenderableWidget(Button.builder(
                        Component.translatable("scavenger.run_history.category", TargetDisplayResolver.categoryName(category)),
                        this::cycleCategory)
                .bounds(this.width / 2 - 65, panelY + 24, 130, 16)
                .build());

        for (int i = 0; i < bestWidgets.size(); i++) {
            RunRecordWidget widget = bestWidgets.get(i);
            widget.setPosition(bestColX, rowsY + i * rowStep);
            this.addRenderableWidget(widget);
        }

        for (int i = 0; i < worstWidgets.size(); i++) {
            RunRecordWidget widget = worstWidgets.get(i);
            widget.setPosition(worstColX, rowsY + i * rowStep);
            this.addRenderableWidget(widget);
        }

        this.addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> this.onClose())
                .bounds(this.width / 2 - 84, panelY + panelHeight - 18, 82, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("scavenger.run_history.more"), button -> Minecraft.getInstance().setScreenAndShow(new DetailsScreen(this)))
                .bounds(this.width / 2 + 2, panelY + panelHeight - 18, 82, 20)
                .build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0x99000000);
        int accentGlowColor = switch (category) {
            case MOB -> 0x5527b2e1;
            case ADVANCEMENT -> 0x55a2b326;
            default -> 0x55fdcd23;
        };
        guiGraphics.fillGradient(0, 0, this.width, this.height, accentGlowColor, 0x11000000);

        guiGraphics.centeredText(this.font, this.title, this.width / 2, panelY + 10, 0xffffffff);

        if (itemsTotal > 0) {
            Component progress = switch (category) {
                case ITEM -> Component.translatable("scavenger.items_found", itemsFound, itemsTotal);
                case MOB -> Component.translatable("scavenger.mobs_found", itemsFound, itemsTotal);
                case ADVANCEMENT -> Component.translatable("scavenger.advancements_found", itemsFound, itemsTotal);
            };
            guiGraphics.centeredText(this.font, progress, this.width / 2, panelY + panelHeight - 28, 0xffffffff);
        }

        if (empty) {
            guiGraphics.centeredText(this.font, Component.translatable("scavenger.run_history.empty"),
                    this.width / 2, panelY + TOP_PADDING, 0xffbbbbbb);
        } else {
            int bestColX = panelX + 6;
            int worstColX = panelX + 6 + COLUMN_WIDTH + COLUMN_GAP;
            int headerY = panelY + TOP_PADDING;

            Component bestHeader = Component.translatable("scavenger.run_history.best");
            guiGraphics.text(this.font, bestHeader,
                    bestColX + COLUMN_WIDTH / 2 - this.font.width(bestHeader) / 2,
                    headerY, 0xffffcc00, false);

            Component worstHeader = Component.translatable("scavenger.run_history.worst");
            guiGraphics.text(this.font, worstHeader,
                    worstColX + COLUMN_WIDTH / 2 - this.font.width(worstHeader) / 2,
                    headerY, 0xffffcc00, false);
        }

        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    public ScavengerSavedData.GameType getCategory() {
        return category;
    }

    private void cycleCategory(Button button) {
        category = TargetDisplayResolver.nextCategory(category);
        rebuild();
        this.minecraft.execute(this::rebuildWidgets);
    }

    public void refreshCategory() {
        rebuild();
        this.minecraft.execute(this::rebuildWidgets);
    }

    private static Set<Item> configuredRollableItems() {
        if (Scavenger.CONFIG.gameplay.rollableItems == null) {
            return Set.of();
        }

        Set<Item> configuredItems = new HashSet<>(Scavenger.CONFIG.gameplay.rollableItems);
        configuredItems.removeIf(item -> item == null || item == Items.AIR);
        return configuredItems;
    }

    private static boolean isBaseRollableItem(Item item) {
        if (item == Items.AIR) {
            return false;
        }
        return Minecraft.getInstance().level == null || !item.getDefaultInstance().is(Scavenger.UNROLLABLE_BY_DEFAULT);
    }

    private static boolean isRollableItem(Item item, Set<Item> configuredItems) {
        if (!isBaseRollableItem(item)) {
            return false;
        }
        if (configuredItems.isEmpty()) {
            return true;
        }
        boolean isConfigured = configuredItems.contains(item);
        return Scavenger.CONFIG.gameplay.rollableItemsIsBlacklist != isConfigured;
    }

    private static int countRollableItems(Set<Item> configuredItems, Set<Identifier> foundTargets) {
        return (int) BuiltInRegistries.ITEM.stream()
                .filter(item -> isRollableItem(item, configuredItems)
                        || (isBaseRollableItem(item) && foundTargets.contains(BuiltInRegistries.ITEM.getKey(item))))
                .count();
    }

    private static int countRollableMobs(Set<Identifier> foundTargets) {
        return (int) BuiltInRegistries.ENTITY_TYPE.stream()
                .filter(entityType -> MobWheel.isRollableMob(entityType)
                        || foundTargets.contains(EntityType.getKey(entityType)))
                .count();
    }

    private static int countRollableAdvancements(Set<Identifier> foundTargets) {
        int total = ClientScavengerData.advancementTotal;
        for (Identifier id : foundTargets) {
            if (!Scavenger.CONFIG.gameplay.isAdvancementAllowed(id)) {
                total++;
            }
        }
        return total;
    }
}
