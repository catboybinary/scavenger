package meow.binary.scavenger.client.screen;

import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.EaseType;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.TransitionType;
import it.hurts.shatterbyte.shatterlib.client.particle.UIParticle;
import it.hurts.shatterbyte.shatterlib.util.ShatterColor;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.ClientScavengerData;
import meow.binary.scavenger.client.ScavengerClient;
import meow.binary.scavenger.client.particle.ConfettiUIParticle;
import meow.binary.scavenger.client.screen.widget.MobWheel;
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
    private static final float ITEM_NAME_SCALE = 0.66f;
    private static final int ITEM_NAME_LINE_STEP = 10;
    private static final long ITEM_NAME_SCROLL_PERIOD_MS = 5000L;
    private static final float ITEM_NAME_SCROLL_HOLD_RATIO = 0.22f;

    private final Random confettiRandom = new Random();
    private final Tween tween = Tween.create();
    private final Tween sizeTween = Tween.create();

    private Button disconnectButton;
    private float value = 0;
    private boolean spawnedConfetti;
    private Component seedText = Component.empty();
    private String seedValue = "";
    private int seedX;
    private int seedY;
    private int seedWidth;
    private int seedHeight;

    private float size = 0f;

    private void setValue(float value) {
        this.value = value;
    }

    public VictoryScreen() {
        super(Component.empty());
        tween.tweenMethod(this::setValue, 0f, Mth.PI*2, 4d);
        tween.tweenRunnable(() -> {if (Minecraft.getInstance().gui.screen() != this) tween.kill();});
        tween.setLoops(-1);
        tween.start();

        sizeTween.tweenMethod(this::setSize, 0f, 1f, 1f).setEaseType(EaseType.EASE_OUT).setTransitionType(TransitionType.EXPO);
        sizeTween.start();
    }

    @Override
    protected void init() {
        int panelX = this.width / 2 - PANEL_WIDTH / 2;
        int panelY = this.height / 2 - PANEL_HEIGHT / 2;
        Font font = Minecraft.getInstance().font;

        this.seedValue = resolveWorldSeed();
        this.seedText = Component.translatable("scavenger.victory.seed", this.seedValue);
        this.seedWidth = font.width(this.seedText);
        this.seedHeight = font.lineHeight;
        this.seedX = panelX + (PANEL_WIDTH - this.seedWidth) / 2;
        this.seedY = panelY + PANEL_HEIGHT - 45;

        int disconnectButtonX = panelX + (PANEL_WIDTH - BUTTON_WIDTH) / 2;
        int disconnectButtonY = panelY + PANEL_HEIGHT - 33;

        this.disconnectButton = Button.builder(
                        CommonComponents.disconnectButtonLabel(this.minecraft.isLocalServer()),
                        button -> {
                            button.active = false;
                            this.minecraft
                                    .getReportingContext()
                                    .draftReportHandled(this.minecraft, this, () -> this.minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true);
                        }
                )
                .bounds(disconnectButtonX + 10 + 1, disconnectButtonY, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build();
        this.addRenderableWidget(this.disconnectButton);
        this.addRenderableWidget(Button.builder(Component.literal("★"), b ->
                        Minecraft.getInstance().gui.setScreen(new RunHistoryScreen(this, ClientScavengerData.gameType)))
                .bounds(disconnectButtonX - 10 - 1, disconnectButtonY, 20, 20)
                .tooltip(Tooltip.create(Component.translatable("scavenger.run_history")))
                .build());

        if (!spawnedConfetti) {
            spawnedConfetti = true;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VAULT_OPEN_SHUTTER, 1f));
            //spawnConfettiBurst();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        ScavengerSavedData.GameType gameType = ClientScavengerData.gameType;
        renderBackdrop(gameType, guiGraphics);

        Font font = Minecraft.getInstance().font;
        int panelX = this.width / 2 - PANEL_WIDTH / 2;
        int panelY = this.height / 2 - PANEL_HEIGHT / 2;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.width/2f, this.height/2f);
        guiGraphics.pose().scale(size);
        guiGraphics.pose().translate(-this.width/2f, -this.height/2f);

        renderPanel(gameType, guiGraphics, panelX, panelY);
        renderTitle(gameType, guiGraphics, font, panelY+8);
        renderResult(gameType, guiGraphics, font, panelX, panelY);
        renderSeed(gameType, guiGraphics, font, mouseX, mouseY);
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.pose().popMatrix();
    }


    private void renderBackdrop(ScavengerSavedData.GameType gameType, GuiGraphicsExtractor guiGraphics) {
        int accentGlowColor = switch (gameType) {
            case MOB -> withAlpha(0xff27b2e1, (int) (0x55*size));
            case ADVANCEMENT -> withAlpha(0xffa2b326, (int) (0x55*size));
            default -> withAlpha(0xfffdcd23, (int) (0x55 * size));
        };
        guiGraphics.fill(0, 0, this.width, this.height, 0x99000000);
        guiGraphics.fillGradient(0, 0, this.width, this.height, accentGlowColor, 0x11000000);
    }

    private void renderPanel(ScavengerSavedData.GameType gameType, GuiGraphicsExtractor guiGraphics, int x, int y) {
        switch (gameType) {
            case ITEM -> guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ITEM_PANEL, x, y, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);
            case MOB -> guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MOB_PANEL, x, y, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);
            case ADVANCEMENT -> guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ADVANCEMENT_PANEL, x, y, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);
        }
    }

    private void renderTitle(ScavengerSavedData.GameType gameType, GuiGraphicsExtractor guiGraphics, Font font, int panelY) {
        Component victoryText = Component.translatable("scavenger.victory");
        float bob = CONFIG.misc.staticVictoryTitle ? 0 : Mth.cos(value) * 2f;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.width / 2f, panelY + 26 + bob);
        guiGraphics.pose().scale(1.5f, 1.5f);
        float rot = CONFIG.misc.staticVictoryTitle ? 0 : Mth.sin(value) / 12f;
        guiGraphics.pose().rotate(rot);
        guiGraphics.text(font, victoryText, -font.width(victoryText) / 2, -4, 0xfff8ffff, true);
        guiGraphics.pose().popMatrix();
    }

    private void renderResult(ScavengerSavedData.GameType gameType, GuiGraphicsExtractor guiGraphics, Font font, int panelX, int panelY) {
        switch (gameType) {
            case ITEM -> this.renderItemResult(guiGraphics, font, panelX, panelY);
            case MOB -> this.renderMobResult(guiGraphics, font, panelX, panelY);
            case ADVANCEMENT -> this.renderAdvancementResult(guiGraphics, font, panelX, panelY);
        }
    }

    private void renderItemResult(GuiGraphicsExtractor guiGraphics, Font font, int panelX, int panelY) {
        Level level = Minecraft.getInstance().level;
        float tickrate = level == null ? 20f : level.tickRateManager().tickrate();
        double ticks = ClientScavengerData.winTimestamp;
        double totalSeconds = ticks / tickrate;
        ItemStack stack = ClientScavengerData.item.getDefaultInstance();
        Component modifierName = Modifiers.getName(ClientScavengerData.modifier);
        int itemBoxX = panelX + 37;
        int itemBoxY = panelY + 76;
        int itemBoxSize = 56;
        int rightStartX = panelX + 122;
        int hours = (int)(totalSeconds / 3600);
        int minutes = (int)((totalSeconds % 3600) / 60);
        int seconds = (int)(totalSeconds % 60);
        int millis = (int)((totalSeconds - Math.floor(totalSeconds)) * 100);
        String time = String.format("%d:%02d:%02d", hours, minutes, seconds);
        String ms = String.format(".%02d", millis);
        int timerTextWidth = font.width(time) * 2 + font.width(ms);
        int timerBoxPaddingX = 5;
        int timerBoxPaddingTop = 5;
        int timerBoxPaddingBottom = 4;
        int timerBoxX = rightStartX;
        int timerBoxY = itemBoxY;
        int timerX = timerBoxX+timerBoxPaddingX;
        int timerY = timerBoxY+timerBoxPaddingTop;
        int timerBoxWidth = 82;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(itemBoxX + itemBoxSize/2f, itemBoxY + itemBoxSize/2f);
        guiGraphics.pose().scale(2f, 2f);
        guiGraphics.item(stack, -8, -8);
        guiGraphics.itemDecorations(font, stack, -8, -8);
        guiGraphics.pose().popMatrix();

        int itemNameBoxX = panelX + 39;
        int itemNameBoxY = panelY + 144;
        int itemNameBoxWidth = 52;
        int itemNameBoxHeight = 14;

        renderScrollingTextBox(guiGraphics, font, stack.getHoverName(), itemNameBoxX, itemNameBoxY, itemNameBoxWidth, itemNameBoxHeight, 0xffffffff);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(timerX, timerY);
        if (timerTextWidth > timerBoxWidth) {
            float factor = (float) timerBoxWidth / timerTextWidth;
            guiGraphics.pose().translate(0, (1 - factor) * 9);
            guiGraphics.pose().scale(factor);
        }
        ScavengerClient.renderTimerText(guiGraphics, font, totalSeconds, 0, 0, true, new ShatterColor(0xffffe6c8), false);
        guiGraphics.pose().popMatrix();


        int modifierCenterX = panelX+166;
        int modifierCenterY = panelY+135;
        List<FormattedCharSequence> sequences = font.split(modifierName, 100);
        int modifierValueY = modifierCenterY - 5 * (sequences.size() - 1);

        for (FormattedCharSequence sequence : sequences) {
            guiGraphics.text(font, sequence, modifierCenterX - font.width(sequence)/2, modifierValueY, 0xff7e3926, false);
            modifierValueY+=10;
        }
    }

    private void renderMobResult(GuiGraphicsExtractor guiGraphics, Font font, int panelX, int panelY) {
        Level level = Minecraft.getInstance().level;
        float tickrate = level == null ? 20f : level.tickRateManager().tickrate();
        double ticks = ClientScavengerData.winTimestamp;
        double totalSeconds = ticks / tickrate;
        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(ClientScavengerData.getTargetId());
        ItemStack stack = MobWheel.createSpawnEgg(entityType);
        Component modifierName = Modifiers.getName(ClientScavengerData.modifier);
        int itemBoxX = panelX + 37;
        int itemBoxY = panelY + 76;
        int itemBoxSize = 56;
        int rightStartX = panelX + 122;
        int hours = (int)(totalSeconds / 3600);
        int minutes = (int)((totalSeconds % 3600) / 60);
        int seconds = (int)(totalSeconds % 60);
        int millis = (int)((totalSeconds - Math.floor(totalSeconds)) * 100);
        String time = String.format("%d:%02d:%02d", hours, minutes, seconds);
        String ms = String.format(".%02d", millis);
        int timerTextWidth = font.width(time) * 2 + font.width(ms);
        int timerBoxPaddingX = 5;
        int timerBoxPaddingTop = 5;
        int timerBoxPaddingBottom = 4;
        int timerBoxX = rightStartX;
        int timerBoxY = itemBoxY;
        int timerX = timerBoxX+timerBoxPaddingX;
        int timerY = timerBoxY+timerBoxPaddingTop;
        int timerBoxWidth = 82;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(itemBoxX + itemBoxSize/2f, itemBoxY + itemBoxSize/2f);
        guiGraphics.pose().scale(2f, 2f);
        guiGraphics.item(stack, -8, -8);
        guiGraphics.itemDecorations(font, stack, -8, -8);
        guiGraphics.pose().popMatrix();

        int itemNameBoxX = panelX + 39;
        int itemNameBoxY = panelY + 144;
        int itemNameBoxWidth = 52;
        int itemNameBoxHeight = 14;

        renderScrollingTextBox(guiGraphics, font, entityType.getDescription(), itemNameBoxX, itemNameBoxY, itemNameBoxWidth, itemNameBoxHeight, 0xffffffff);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(timerX, timerY);
        if (timerTextWidth > timerBoxWidth) {
            float factor = (float) timerBoxWidth / timerTextWidth;
            guiGraphics.pose().translate(0, (1 - factor) * 9);
            guiGraphics.pose().scale(factor);
        }
        ScavengerClient.renderTimerText(guiGraphics, font, totalSeconds, 0, 0, true, new ShatterColor(0xffffe6c8), false);
        guiGraphics.pose().popMatrix();


        int modifierCenterX = panelX+166;
        int modifierCenterY = panelY+135;
        List<FormattedCharSequence> sequences = font.split(modifierName, 100);
        int modifierValueY = modifierCenterY - 5 * (sequences.size() - 1);

        for (FormattedCharSequence sequence : sequences) {
            guiGraphics.text(font, sequence, modifierCenterX - font.width(sequence)/2, modifierValueY, 0xff7e3926, false);
            modifierValueY+=10;
        }
    }

    private void renderAdvancementResult(GuiGraphicsExtractor guiGraphics, Font font, int panelX, int panelY) {
        Level level = Minecraft.getInstance().level;
        float tickrate = level == null ? 20f : level.tickRateManager().tickrate();
        double ticks = ClientScavengerData.winTimestamp;
        double totalSeconds = ticks / tickrate;
        ItemStack stack = ClientScavengerData.advancement.icon();
        Component modifierName = Modifiers.getName(ClientScavengerData.modifier);
        int itemBoxX = panelX + 45;
        int itemBoxY = panelY + 78;
        int itemBoxSize = 20;
        int rightStartX = panelX + 34;
        int hours = (int)(totalSeconds / 3600);
        int minutes = (int)((totalSeconds % 3600) / 60);
        int seconds = (int)(totalSeconds % 60);
        int millis = (int)((totalSeconds - Math.floor(totalSeconds)) * 100);
        String time = String.format("%d:%02d:%02d", hours, minutes, seconds);
        String ms = String.format(".%02d", millis);
        int timerTextWidth = font.width(time) * 2 + font.width(ms);
        int timerBoxPaddingX = 5;
        int timerBoxPaddingTop = 5;
        int timerBoxPaddingBottom = 4;
        int timerBoxX = rightStartX;
        int timerBoxY = panelY+132;
        int timerX = timerBoxX+timerBoxPaddingX;
        int timerY = timerBoxY+timerBoxPaddingTop;
        int timerBoxWidth = 82;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(itemBoxX + itemBoxSize/2f, itemBoxY + itemBoxSize/2f);
        guiGraphics.item(stack, -8, -8);
        guiGraphics.itemDecorations(font, stack, -8, -8);
        guiGraphics.pose().popMatrix();

        int itemNameX = panelX + 72;
        int itemNameY = panelY + 79;
        int itemNameBoxWidth = 136;

        AdvancementType type = ClientScavengerData.advancement.type();
        int titleColor = type == AdvancementType.CHALLENGE ? -30465 : -256;
        guiGraphics.text(font, type.getDisplayName(), itemNameX, itemNameY, titleColor, false);
        renderScrollingTextLine(guiGraphics, font, ClientScavengerData.advancement.name(), itemNameX, itemNameY + 11, itemNameBoxWidth, 0xffffffff);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(timerX, timerY);
        if (timerTextWidth > timerBoxWidth) {
            float factor = (float) timerBoxWidth / timerTextWidth;
            guiGraphics.pose().translate(0, (1 - factor) * 9);
            guiGraphics.pose().scale(factor);
        }
        ScavengerClient.renderTimerText(guiGraphics, font, totalSeconds, 0, 0, true, new ShatterColor(0xffffe6c8), false);
        guiGraphics.pose().popMatrix();


        int modifierCenterX = panelX+179;
        int modifierCenterY = panelY+140;
        List<FormattedCharSequence> sequences = font.split(modifierName, 76);
        int modifierValueY = modifierCenterY - 5 * (sequences.size() - 1);

        for (FormattedCharSequence sequence : sequences) {
            guiGraphics.text(font, sequence, modifierCenterX - font.width(sequence)/2, modifierValueY, 0xff7e3926, false);
            modifierValueY+=10;
        }
    }

    private void renderSeed(ScavengerSavedData.GameType gameType, GuiGraphicsExtractor guiGraphics, Font font, int mouseX, int mouseY) {
        boolean hovered = isMouseOverSeed(mouseX, mouseY);
        int color = hovered ? 0xffffffff : 0xffffe6c8;

        guiGraphics.text(font, this.seedText, this.seedX, this.seedY, color, true);
    }

    private void renderScrollingTextBox(GuiGraphicsExtractor guiGraphics, Font font, Component text, int x, int y, int width, int height, int color) {
        List<FormattedCharSequence> lines = font.split(text, (int) (width / ITEM_NAME_SCALE));
        float visibleHeight = height / ITEM_NAME_SCALE;
        float contentHeight = lines.isEmpty() ? 0 : (lines.size() - 1) * ITEM_NAME_LINE_STEP + font.lineHeight;
        float scrollOffset = 0f;
        float startY;

        if (contentHeight <= visibleHeight) {
            startY = -contentHeight / 2f;
        } else {
            float overflow = contentHeight - visibleHeight;
            float phase = (System.currentTimeMillis() % ITEM_NAME_SCROLL_PERIOD_MS) / (float) ITEM_NAME_SCROLL_PERIOD_MS;
            float triangle = getHeldTrianglePhase(phase, ITEM_NAME_SCROLL_HOLD_RATIO);
            startY = -visibleHeight / 2f;
            scrollOffset = -overflow * triangle;
        }

        guiGraphics.enableScissor(x, y, x + width, y + height);
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(x + width / 2f, y + height / 2f);
        guiGraphics.pose().scale(ITEM_NAME_SCALE);
        guiGraphics.pose().translate(0f, scrollOffset);

        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            int lineX = -font.width(line) / 2;
            int lineY = Mth.floor(startY + i * ITEM_NAME_LINE_STEP);
            guiGraphics.text(font, line, lineX, lineY, color, true);
        }

        guiGraphics.pose().popMatrix();
        guiGraphics.disableScissor();
    }

    private void renderScrollingTextLine(GuiGraphicsExtractor guiGraphics, Font font, Component text, int x, int y, int width, int color) {
        int textWidth = font.width(text);
        float scrollOffset = 0f;

        if (textWidth > width) {
            float overflow = textWidth - width;
            float phase = (System.currentTimeMillis() % ITEM_NAME_SCROLL_PERIOD_MS) / (float) ITEM_NAME_SCROLL_PERIOD_MS;
            float triangle = getHeldTrianglePhase(phase, ITEM_NAME_SCROLL_HOLD_RATIO);
            scrollOffset = -overflow * triangle;
        }

        guiGraphics.enableScissor(x, y, x + width, y + font.lineHeight);
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(x + scrollOffset, y);
        guiGraphics.text(font, text, 0, 0, color, false);
        guiGraphics.pose().popMatrix();
        guiGraphics.disableScissor();
    }

    private static float getHeldTrianglePhase(float phase, float holdRatio) {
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

    private void spawnConfettiBurst() {
        int originX = this.width / 2;
        int originY = this.height / 2 - 72;

        for (int i = 0; i < 140; i++) {
            float direction = confettiRandom.nextFloat(-0.9f, 0.9f);
            ConfettiUIParticle particle = new ConfettiUIParticle(
                    confettiRandom.nextFloat(7f, 18f),
                    confettiRandom.nextInt(45, 90),
                    originX + confettiRandom.nextInt(-48, 49),
                    originY + confettiRandom.nextInt(-8, 16),
                    UIParticle.Layer.SCREEN,
                    1
            );

            ShatterColor color = ShatterColor.fromHSV(0.15f * confettiRandom.nextInt(7), 0.9f, 1f, 1f);
            particle.getTransform().setSize(new Vector2f(1, 1).mul(confettiRandom.nextFloat(0.8f, 1.8f)));
            particle.getTransform().setRoll(confettiRandom.nextFloat(-30f, 30f));
            particle.setFriction(confettiRandom.nextFloat(0.01f, 0.04f));
            particle.setRollVelocity(confettiRandom.nextFloat(-1.2f, 1.2f));
            particle.setDirection(direction, -1);
            particle.setColors(color, color, color.multiply(1f, 1f, 1f, 0f));
            particle.setScreen(this);
            particle.getTransform().updateOldValues();
            particle.instantiate();
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00ffffff);
    }

    @Override
    public void onClose() {
        super.onClose();
        tween.kill();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() == 0 && isMouseOverSeed(event.x(), event.y()) && !this.seedValue.isEmpty() && !"?".equals(this.seedValue)) {
            Minecraft.getInstance().keyboardHandler.setClipboard(this.seedValue);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.25f));
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.sendSystemMessage(Component.translatable("scavenger.victory.seed_copied"));
            }
            return true;
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    public void setSize(float size) {
        this.size = size;
    }
}
