package meow.binary.scavenger.client.screen;

import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.EaseType;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.TransitionType;
import it.hurts.shatterbyte.shatterlib.client.particle.UIParticle;
import it.hurts.shatterbyte.shatterlib.util.ShatterColor;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.ClientScavengerData;
import meow.binary.scavenger.client.ScavengerClient;
import meow.binary.scavenger.client.ScavengerTimeFormat;
import meow.binary.scavenger.client.particle.ConfettiUIParticle;
import meow.binary.scavenger.client.screen.widget.MobWheel;
import meow.binary.scavenger.data.AdvancementEntry;
import meow.binary.scavenger.data.ScavengerSavedData;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector2f;

import java.util.List;
import java.util.Random;

import static meow.binary.scavenger.Scavenger.CONFIG;

public class VictoryScreen extends Screen {
    private static final int PANEL_WIDTH = 246;
    private static final int PANEL_HEIGHT = 216;
    private static final int BUTTON_WIDTH = 128;
    private static final int BUTTON_HEIGHT = 20;

    private static final Identifier ITEM_PANEL = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/victory/item_panel.png");
    private static final Identifier MOB_PANEL = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/victory/mob_panel.png");
    private static final Identifier ADVANCEMENT_PANEL = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/victory/advancement_panel.png");

    private static final int PANEL_ACCENT_ALPHA = 0x55;
    private static final int ITEM_ACCENT_COLOR = 0xfffdcd23;
    private static final int MOB_ACCENT_COLOR = 0xff27b2e1;
    private static final int ADVANCEMENT_ACCENT_COLOR = 0xffa2b326;

    private static final int TARGET_TEXT_COLOR = 0xffffffff;
    private static final int MODIFIER_TEXT_COLOR = 0xff7e3926;
    private static final int SEED_TEXT_COLOR = 0xffffe6c8;
    private static final int SEED_HOVER_TEXT_COLOR = 0xffffffff;
    private static final int TIMER_TEXT_COLOR = 0xffffe6c8;

    private static final int ADVANCEMENT_TYPE_COLOR = 0xffffff00;
    private static final int ADVANCEMENT_CHALLENGE_TYPE_COLOR = 0xffff88ff;

    private static final float TARGET_TEXT_SCALE = 0.66f;
    private static final int TEXT_LINE_STEP = 10;
    private static final long TEXT_SCROLL_PERIOD_MS = 5000L;
    private static final float TEXT_SCROLL_HOLD_RATIO = 0.22f;

    private static final int TIMER_BOX_WIDTH = 82;
    private static final int TIMER_BOX_PADDING_X = 5;
    private static final int TIMER_BOX_PADDING_Y = 5;

    private static final int ITEM_ICON_CENTER_X = 65;
    private static final int ITEM_ICON_CENTER_Y = 104;
    private static final float ITEM_ICON_SCALE = 2f;
    private static final int ITEM_NAME_BOX_X = 39;
    private static final int ITEM_NAME_BOX_Y = 144;
    private static final int ITEM_NAME_BOX_WIDTH = 52;
    private static final int ITEM_NAME_BOX_HEIGHT = 14;
    private static final int ITEM_TIMER_BOX_X = 122;
    private static final int ITEM_TIMER_BOX_Y = 76;
    private static final int ITEM_MODIFIER_CENTER_X = 166;
    private static final int ITEM_MODIFIER_CENTER_Y = 135;
    private static final int ITEM_MODIFIER_WRAP_WIDTH = 100;

    private static final int ADVANCEMENT_ICON_CENTER_X = 55;
    private static final int ADVANCEMENT_ICON_CENTER_Y = 88;
    private static final float ADVANCEMENT_ICON_SCALE = 1f;
    private static final int ADVANCEMENT_TEXT_X = 72;
    private static final int ADVANCEMENT_TEXT_Y = 79;
    private static final int ADVANCEMENT_NAME_WIDTH = 136;
    private static final int ADVANCEMENT_NAME_OFFSET_Y = 11;
    private static final int ADVANCEMENT_TIMER_BOX_X = 34;
    private static final int ADVANCEMENT_TIMER_BOX_Y = 132;
    private static final int ADVANCEMENT_MODIFIER_CENTER_X = 179;
    private static final int ADVANCEMENT_MODIFIER_CENTER_Y = 140;
    private static final int ADVANCEMENT_MODIFIER_WRAP_WIDTH = 76;

    private final Random confettiRandom = new Random();
    private final Tween tween = Tween.create();
    private final Tween sizeTween = Tween.create();

    private float value;
    private float size;
    private boolean spawnedConfetti;
    private Component seedText = Component.empty();
    private String seedValue = "";
    private int seedX;
    private int seedY;
    private int seedWidth;
    private int seedHeight;

    public VictoryScreen() {
        super(Component.empty());
        this.tween.tweenMethod(v -> this.value = v, 0f, Mth.PI * 2, 4d);
        this.tween.tweenRunnable(() -> {
            if (Minecraft.getInstance().gui.screen() != this) {
                this.tween.kill();
            }
        });
        this.tween.setLoops(-1);
        this.tween.start();

        this.sizeTween.tweenMethod(v -> this.size = v, 0f, 1f, 1d)
                .setEaseType(EaseType.EASE_OUT)
                .setTransitionType(TransitionType.EXPO);
        this.sizeTween.start();
    }

    @Override
    protected void init() {
        Font font = Minecraft.getInstance().font;
        int panelX = panelX();
        int panelY = panelY();

        this.seedValue = resolveWorldSeed();
        this.seedText = Component.translatable("scavenger.victory.seed", this.seedValue);
        this.seedWidth = font.width(this.seedText);
        this.seedHeight = font.lineHeight;
        this.seedX = panelX + (PANEL_WIDTH - this.seedWidth) / 2;
        this.seedY = panelY + PANEL_HEIGHT - 45;

        int buttonX = panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
        int buttonY = panelY + PANEL_HEIGHT - 33;

        this.addRenderableWidget(Button.builder(
                        CommonComponents.disconnectButtonLabel(this.minecraft.isLocalServer()),
                        button -> {
                            button.active = false;
                            this.minecraft
                                    .getReportingContext()
                                    .draftReportHandled(this.minecraft, this, () -> this.minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true);
                        }
                )
                .bounds(buttonX + 11, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("★"), button ->
                        Minecraft.getInstance().gui.setScreen(new RunHistoryScreen(this, ClientScavengerData.gameType)))
                .bounds(buttonX - 11, buttonY, 20, 20)
                .tooltip(Tooltip.create(Component.translatable("scavenger.run_history")))
                .build());

        playVictorySoundOnce();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        ScavengerSavedData.GameType gameType = ClientScavengerData.gameType;
        Font font = Minecraft.getInstance().font;

        renderBackdrop(gameType, guiGraphics);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.width / 2f, this.height / 2f);
        guiGraphics.pose().scale(this.size);
        guiGraphics.pose().translate(-this.width / 2f, -this.height / 2f);

        renderPanel(gameType, guiGraphics, panelX(), panelY());
        renderTitle(guiGraphics, font);
        renderResult(gameType, guiGraphics, font);
        renderSeed(guiGraphics, font, mouseX, mouseY);
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.pose().popMatrix();
    }

    private int panelX() {
        return this.width / 2 - PANEL_WIDTH / 2;
    }

    private int panelY() {
        return this.height / 2 - PANEL_HEIGHT / 2;
    }

    private void renderBackdrop(ScavengerSavedData.GameType gameType, GuiGraphicsExtractor guiGraphics) {
        int glowColor = withAlpha(accentColor(gameType), (int) (PANEL_ACCENT_ALPHA * this.size));
        guiGraphics.fill(0, 0, this.width, this.height, 0x99000000);
        guiGraphics.fillGradient(0, 0, this.width, this.height, glowColor, 0x11000000);
    }

    private static int accentColor(ScavengerSavedData.GameType gameType) {
        return switch (gameType) {
            case ITEM -> ITEM_ACCENT_COLOR;
            case MOB -> MOB_ACCENT_COLOR;
            case ADVANCEMENT -> ADVANCEMENT_ACCENT_COLOR;
        };
    }

    private void renderPanel(ScavengerSavedData.GameType gameType, GuiGraphicsExtractor guiGraphics, int x, int y) {
        Identifier texture = switch (gameType) {
            case ITEM -> ITEM_PANEL;
            case MOB -> MOB_PANEL;
            case ADVANCEMENT -> ADVANCEMENT_PANEL;
        };

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);
    }

    private void renderTitle(GuiGraphicsExtractor guiGraphics, Font font) {
        Component victoryText = Component.translatable("scavenger.victory");
        boolean still = CONFIG.misc.staticVictoryTitle;
        float bob = still ? 0f : Mth.cos(this.value) * 2f;
        float rotation = still ? 0f : Mth.sin(this.value) / 12f;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.width / 2f, panelY() + 34 + bob);
        guiGraphics.pose().scale(1.5f, 1.5f);
        guiGraphics.pose().rotate(rotation);
        guiGraphics.text(font, victoryText, -font.width(victoryText) / 2, -4, 0xfff8ffff, true);
        guiGraphics.pose().popMatrix();
    }

    private void renderResult(ScavengerSavedData.GameType gameType, GuiGraphicsExtractor guiGraphics, Font font) {
        int panelX = panelX();
        int panelY = panelY();

        switch (gameType) {
            case ITEM -> renderItemResult(guiGraphics, font, panelX, panelY);
            case MOB -> renderMobResult(guiGraphics, font, panelX, panelY);
            case ADVANCEMENT -> renderAdvancementResult(guiGraphics, font, panelX, panelY);
        }
    }

    private void renderItemResult(GuiGraphicsExtractor guiGraphics, Font font, int panelX, int panelY) {
        ItemStack stack = ClientScavengerData.item.getDefaultInstance();
        renderItemLikeResult(guiGraphics, font, panelX, panelY, stack, stack.getHoverName());
    }

    private void renderMobResult(GuiGraphicsExtractor guiGraphics, Font font, int panelX, int panelY) {
        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(ClientScavengerData.getTargetId());
        renderItemLikeResult(guiGraphics, font, panelX, panelY, MobWheel.createSpawnEgg(entityType), entityType.getDescription());
    }

    private void renderItemLikeResult(GuiGraphicsExtractor guiGraphics, Font font, int panelX, int panelY,
                                      ItemStack stack, Component name) {
        renderTargetIcon(guiGraphics, font, stack,
                panelX + ITEM_ICON_CENTER_X, panelY + ITEM_ICON_CENTER_Y, ITEM_ICON_SCALE);
        renderScrollingTextBox(guiGraphics, font, name,
                panelX + ITEM_NAME_BOX_X, panelY + ITEM_NAME_BOX_Y,
                ITEM_NAME_BOX_WIDTH, ITEM_NAME_BOX_HEIGHT, TARGET_TEXT_COLOR);
        renderTimerBox(guiGraphics, font, panelX + ITEM_TIMER_BOX_X, panelY + ITEM_TIMER_BOX_Y);
        renderModifierName(guiGraphics, font,
                panelX + ITEM_MODIFIER_CENTER_X, panelY + ITEM_MODIFIER_CENTER_Y, ITEM_MODIFIER_WRAP_WIDTH);
    }

    private void renderAdvancementResult(GuiGraphicsExtractor guiGraphics, Font font, int panelX, int panelY) {
        AdvancementEntry advancement = ClientScavengerData.advancement;
        AdvancementType type = advancement.type();
        int typeColor = type == AdvancementType.CHALLENGE
                ? ADVANCEMENT_CHALLENGE_TYPE_COLOR
                : ADVANCEMENT_TYPE_COLOR;

        renderTargetIcon(guiGraphics, font, advancement.icon(),
                panelX + ADVANCEMENT_ICON_CENTER_X, panelY + ADVANCEMENT_ICON_CENTER_Y, ADVANCEMENT_ICON_SCALE);

        int textX = panelX + ADVANCEMENT_TEXT_X;
        int textY = panelY + ADVANCEMENT_TEXT_Y;
        guiGraphics.text(font, type.getDisplayName(), textX, textY, typeColor, false);
        renderScrollingTextLine(guiGraphics, font, advancement.name(),
                textX, textY + ADVANCEMENT_NAME_OFFSET_Y, ADVANCEMENT_NAME_WIDTH, TARGET_TEXT_COLOR);

        renderTimerBox(guiGraphics, font, panelX + ADVANCEMENT_TIMER_BOX_X, panelY + ADVANCEMENT_TIMER_BOX_Y);
        renderModifierName(guiGraphics, font,
                panelX + ADVANCEMENT_MODIFIER_CENTER_X, panelY + ADVANCEMENT_MODIFIER_CENTER_Y,
                ADVANCEMENT_MODIFIER_WRAP_WIDTH);
    }

    private void renderTargetIcon(GuiGraphicsExtractor guiGraphics, Font font, ItemStack stack,
                                  int centerX, int centerY, float scale) {
        if (stack.isEmpty()) {
            return;
        }

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(centerX, centerY);
        guiGraphics.pose().scale(scale, scale);
        guiGraphics.item(stack, -8, -8);
        guiGraphics.itemDecorations(font, stack, -8, -8);
        guiGraphics.pose().popMatrix();
    }

    private void renderTimerBox(GuiGraphicsExtractor guiGraphics, Font font, int boxX, int boxY) {
        double totalSeconds = ClientScavengerData.winTimestamp / currentTickrate();
        int textWidth = ScavengerTimeFormat.timerWidth(font, totalSeconds, true);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(boxX + TIMER_BOX_PADDING_X, boxY + TIMER_BOX_PADDING_Y);
        if (textWidth > TIMER_BOX_WIDTH) {
            float factor = (float) TIMER_BOX_WIDTH / textWidth;
            guiGraphics.pose().translate(0f, (1f - factor) * 9f);
            guiGraphics.pose().scale(factor);
        }
        ScavengerClient.renderTimerText(guiGraphics, font, totalSeconds, 0, 0, true,
                new ShatterColor(TIMER_TEXT_COLOR), false);
        guiGraphics.pose().popMatrix();
    }

    private static double currentTickrate() {
        Level level = Minecraft.getInstance().level;
        return level == null ? 20d : level.tickRateManager().tickrate();
    }

    private void renderModifierName(GuiGraphicsExtractor guiGraphics, Font font,
                                    int centerX, int centerY, int wrapWidth) {
        List<FormattedCharSequence> lines = font.split(Modifiers.getName(ClientScavengerData.modifier), wrapWidth);
        int y = centerY - 5 * (lines.size() - 1);

        for (FormattedCharSequence line : lines) {
            guiGraphics.text(font, line, centerX - font.width(line) / 2, y, MODIFIER_TEXT_COLOR, false);
            y += TEXT_LINE_STEP;
        }
    }

    private void renderSeed(GuiGraphicsExtractor guiGraphics, Font font, int mouseX, int mouseY) {
        int color = isMouseOverSeed(mouseX, mouseY) ? SEED_HOVER_TEXT_COLOR : SEED_TEXT_COLOR;
        guiGraphics.text(font, this.seedText, this.seedX, this.seedY, color, true);
    }

    private void renderScrollingTextBox(GuiGraphicsExtractor guiGraphics, Font font, Component text,
                                        int x, int y, int width, int height, int color) {
        List<FormattedCharSequence> lines = font.split(text, (int) (width / TARGET_TEXT_SCALE));
        float visibleHeight = height / TARGET_TEXT_SCALE;
        float contentHeight = lines.isEmpty() ? 0 : (lines.size() - 1) * TEXT_LINE_STEP + font.lineHeight;
        float scrollOffset = 0f;
        float startY;

        if (contentHeight <= visibleHeight) {
            startY = -contentHeight / 2f;
        } else {
            float overflow = contentHeight - visibleHeight;
            float triangle = scrollPhase();
            startY = -visibleHeight / 2f;
            scrollOffset = -overflow * triangle;
        }

        guiGraphics.enableScissor(x, y, x + width, y + height);
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(x + width / 2f, y + height / 2f);
        guiGraphics.pose().scale(TARGET_TEXT_SCALE);
        guiGraphics.pose().translate(0f, scrollOffset);

        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            int lineX = -font.width(line) / 2;
            int lineY = Mth.floor(startY + i * TEXT_LINE_STEP);
            guiGraphics.text(font, line, lineX, lineY, color, true);
        }

        guiGraphics.pose().popMatrix();
        guiGraphics.disableScissor();
    }

    private void renderScrollingTextLine(GuiGraphicsExtractor guiGraphics, Font font, Component text,
                                         int x, int y, int width, int color) {
        int textWidth = font.width(text);
        float scrollOffset = textWidth > width ? -(textWidth - width) * scrollPhase() : 0f;

        guiGraphics.enableScissor(x, y, x + width, y + font.lineHeight);
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(x + scrollOffset, y);
        guiGraphics.text(font, text, 0, 0, color, false);
        guiGraphics.pose().popMatrix();
        guiGraphics.disableScissor();
    }

    private static float scrollPhase() {
        float phase = (System.currentTimeMillis() % TEXT_SCROLL_PERIOD_MS) / (float) TEXT_SCROLL_PERIOD_MS;
        return heldTrianglePhase(phase, TEXT_SCROLL_HOLD_RATIO);
    }

    private static float heldTrianglePhase(float phase, float holdRatio) {
        float clampedHold = Mth.clamp(holdRatio, 0f, 0.49f);
        float moveSpan = 0.5f - clampedHold;

        if (phase < clampedHold) {
            return 0f;
        }

        if (phase < 0.5f) {
            return (phase - clampedHold) / moveSpan;
        }

        if (phase < 0.5f + clampedHold) {
            return 1f;
        }

        return 1f - (phase - 0.5f - clampedHold) / moveSpan;
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00ffffff);
    }

    private String resolveWorldSeed() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.hasSingleplayerServer()) {
            return Long.toString(minecraft.getSingleplayerServer().overworld().getSeed());
        }

        return "?";
    }

    private boolean isMouseOverSeed(double mouseX, double mouseY) {
        return mouseX >= this.seedX && mouseX < this.seedX + this.seedWidth
                && mouseY >= this.seedY && mouseY < this.seedY + this.seedHeight;
    }

    private boolean canCopySeed() {
        return !this.seedValue.isEmpty() && !"?".equals(this.seedValue);
    }

    private void playVictorySoundOnce() {
        if (this.spawnedConfetti) {
            return;
        }

        this.spawnedConfetti = true;
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VAULT_OPEN_SHUTTER, 1f));
        //spawnConfettiBurst();
    }

    private void spawnConfettiBurst() {
        int originX = this.width / 2;
        int originY = this.height / 2 - 72;

        for (int i = 0; i < 140; i++) {
            float direction = this.confettiRandom.nextFloat(-0.9f, 0.9f);
            ConfettiUIParticle particle = new ConfettiUIParticle(
                    this.confettiRandom.nextFloat(7f, 18f),
                    this.confettiRandom.nextInt(45, 90),
                    originX + this.confettiRandom.nextInt(-48, 49),
                    originY + this.confettiRandom.nextInt(-8, 16),
                    UIParticle.Layer.SCREEN,
                    1
            );

            ShatterColor color = ShatterColor.fromHSV(0.15f * this.confettiRandom.nextInt(7), 0.9f, 1f, 1f);
            particle.getTransform().setSize(new Vector2f(1, 1).mul(this.confettiRandom.nextFloat(0.8f, 1.8f)));
            particle.getTransform().setRoll(this.confettiRandom.nextFloat(-30f, 30f));
            particle.setFriction(this.confettiRandom.nextFloat(0.01f, 0.04f));
            particle.setRollVelocity(this.confettiRandom.nextFloat(-1.2f, 1.2f));
            particle.setDirection(direction, -1);
            particle.setColors(color, color, color.multiply(1f, 1f, 1f, 0f));
            particle.setScreen(this);
            particle.getTransform().updateOldValues();
            particle.instantiate();
        }
    }

    @Override
    public void onClose() {
        super.onClose();
        this.tween.kill();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() == 1 && isMouseOverSeed(event.x(), event.y()) && canCopySeed()) {
            copySeed();
            return true;
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    private void copySeed() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.keyboardHandler.setClipboard(this.seedValue);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.25f));

        if (minecraft.player != null) {
            minecraft.player.sendSystemMessage(Component.translatable("scavenger.victory.seed_copied"));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
