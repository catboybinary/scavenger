package meow.binary.scavenger.client.screen;

import meow.binary.scavenger.client.screen.widget.MobWheel;
import meow.binary.scavenger.data.ScavengerSavedData;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class ManualSelectionScreen extends Screen {
    private final ScavengerWorldCreateScreen parent;
    private final ScavengerSavedData.GameType gameType;
    private final List<Identifier> modifiers = Modifiers.getIds().stream()
            .sorted(Comparator.comparing(identifier -> Modifiers.getName(identifier).getString()))
            .toList();

    private EditBox targetIdBox;
    private CycleButton<Identifier> modifierButton;
    private Button createButton;

    private Item resolvedItem = Items.AIR;
    private Identifier resolvedMob;
    private Identifier resolvedAdvancement;
    private Component resolvedTargetName = Component.empty();
    private ItemStack previewStack = ItemStack.EMPTY;
    private Identifier resolvedModifier = Modifiers.NONE.getId();
    private boolean validTarget;
    private boolean validModifier;

    public ManualSelectionScreen(ScavengerWorldCreateScreen parent) {
        super(Component.translatable("scavenger.manual_selection"));
        this.parent = parent;
        this.gameType = parent.getGameType();
    }

    @Override
    protected void init() {
        int panelWidth = 320;
        int panelHeight = 180;
        int panelX = this.width / 2 - panelWidth / 2;
        int panelY = this.height / 2 - panelHeight / 2;

        this.targetIdBox = new EditBox(this.font, panelX + 20, panelY + 34, panelWidth - 40, 20, this.targetLabel());
        this.targetIdBox.setMaxLength(128);
        this.targetIdBox.setHint(this.targetHint());
        this.targetIdBox.setValue(this.initialTargetId());
        this.targetIdBox.setResponder(value -> this.updateValidation());
        this.addRenderableWidget(this.targetIdBox);

        this.modifierButton = this.addRenderableWidget(
                CycleButton.builder(Modifiers::getName, parent.getChosenModifier())
                        .withValues(this.modifiers)
                        .displayOnlyValue()
                        .create(panelX + 20, panelY + 88, panelWidth - 40, 20, Component.translatable("scavenger.modifier_id"), (button, value) -> {
                            this.resolvedModifier = value;
                            this.updateValidation();
                        })
        );
        this.modifierButton.setValue(parent.getChosenModifier());

        this.addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> this.onClose())
                .bounds(panelX + 20, panelY + panelHeight - 40, 128, 20)
                .build());

        this.createButton = this.addRenderableWidget(Button.builder(Component.translatable("scavenger.create"), button -> this.createWorld())
                .bounds(panelX + panelWidth - 148, panelY + panelHeight - 40, 128, 20)
                .build());

        this.setInitialFocus(this.targetIdBox);
        this.updateValidation();
    }

    private Component targetLabel() {
        return switch (this.gameType) {
            case ITEM -> Component.translatable("scavenger.item_id");
            case MOB -> Component.translatable("scavenger.mob_id");
            case ADVANCEMENT -> Component.translatable("scavenger.advancement_id");
        };
    }

    private Component targetHint() {
        return switch (this.gameType) {
            case ITEM -> Component.literal("minecraft:diamond");
            case MOB -> Component.literal("minecraft:pig");
            case ADVANCEMENT -> Component.literal("minecraft:story/root");
        };
    }

    private Component invalidTargetText() {
        return switch (this.gameType) {
            case ITEM -> Component.translatable("scavenger.invalid_item");
            case MOB -> Component.translatable("scavenger.invalid_mob");
            case ADVANCEMENT -> Component.translatable("scavenger.invalid_advancement");
        };
    }

    private String initialTargetId() {
        return switch (this.gameType) {
            case ITEM -> BuiltInRegistries.ITEM.getKey(parent.getChosenItem()).toString();
            case MOB -> parent.getChosenMob().toString();
            case ADVANCEMENT -> parent.getChosenAdvancement().toString();
        };
    }

    private void updateValidation() {
        this.validTarget = false;
        this.resolvedItem = Items.AIR;
        this.resolvedMob = null;
        this.resolvedAdvancement = null;
        this.resolvedTargetName = Component.empty();
        this.previewStack = ItemStack.EMPTY;

        this.validModifier = this.modifierButton != null;
        if (this.modifierButton != null) {
            this.resolvedModifier = this.modifierButton.getValue();
        } else {
            this.resolvedModifier = Modifiers.NONE.getId();
        }

        Identifier targetId = Identifier.tryParse(this.targetIdBox.getValue().trim());
        if (targetId != null) {
            switch (this.gameType) {
                case ITEM -> this.validateItem(targetId);
                case MOB -> this.validateMob(targetId);
                case ADVANCEMENT -> this.validateAdvancement(targetId);
            }
        }

        if (this.createButton != null) {
            this.createButton.active = this.validTarget && this.validModifier;
        }
    }

    private void validateItem(Identifier targetId) {
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(targetId);
        if (item.isEmpty() || item.get() == Items.AIR) {
            return;
        }

        this.validTarget = true;
        this.resolvedItem = item.get();
        this.resolvedTargetName = this.resolvedItem.getName(this.resolvedItem.getDefaultInstance());
        this.previewStack = this.resolvedItem.getDefaultInstance();
    }

    private void validateMob(Identifier targetId) {
        Optional<EntityType<?>> entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(targetId);
        if (entityType.isEmpty()
                || entityType.get().getCategory() == MobCategory.MISC
                || !DefaultAttributes.hasSupplier(entityType.get())) {
            return;
        }

        this.validTarget = true;
        this.resolvedMob = targetId;
        this.resolvedTargetName = entityType.get().getDescription();
        this.previewStack = MobWheel.createSpawnEgg(entityType.get());
    }

    private void validateAdvancement(Identifier targetId) {
        for (AdvancementHolder holder : this.parent.getAvailableAdvancements()) {
            if (!holder.id().equals(targetId)) {
                continue;
            }

            DisplayInfo display = holder.value().display().orElse(null);
            if (display != null && !display.hidden()) {
                this.validTarget = true;
                this.resolvedAdvancement = targetId;
                this.resolvedTargetName = display.title();
                this.previewStack = display.icon().create();
            }
            return;
        }
    }

    private void createWorld() {
        this.parent.createWorld(this.resolvedItem, this.resolvedMob, this.resolvedAdvancement, this.resolvedModifier);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        //this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        int panelWidth = 320;
        int panelHeight = 180;
        int panelX = this.width / 2 - panelWidth / 2;
        int panelY = this.height / 2 - panelHeight / 2;

        guiGraphics.fill(panelX - 4, panelY - 4, panelX + panelWidth + 4, panelY + panelHeight + 4, 0xaa000000);
        guiGraphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xee1a222b);
        guiGraphics.outline(panelX, panelY, panelWidth, panelHeight, 0xffffffff);

        guiGraphics.centeredText(this.font, this.title, this.width / 2, panelY + 12, 0xffffffff);

        guiGraphics.text(this.font, this.targetLabel(), panelX + 20, panelY + 22, 0xff9fdce7, false);
        guiGraphics.text(this.font, Component.translatable("scavenger.modifier_id"), panelX + 20, panelY + 76, 0xff9fdce7, false);

        Component targetStatus = this.validTarget
                ? this.resolvedTargetName.copy().withStyle(ChatFormatting.GREEN)
                : this.invalidTargetText().copy().withStyle(ChatFormatting.RED);
        Component modifierStatus = this.validModifier
                ? Modifiers.getDescription(this.resolvedModifier).withStyle(ChatFormatting.GREEN)
                : Component.translatable("scavenger.invalid_modifier").withStyle(ChatFormatting.RED);

        guiGraphics.text(this.font, targetStatus, panelX + 20, panelY + 56, 0xffffffff, false);
        guiGraphics.text(this.font, modifierStatus, panelX + 20, panelY + 110, 0xffffffff, false);

        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
        if (!this.previewStack.isEmpty()) {
            guiGraphics.item(this.previewStack, panelX + panelWidth - 38, panelY + 36);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 257 || event.key() == 335) {
            if (this.createButton.active) {
                this.createWorld();
                return true;
            }
        }

        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
