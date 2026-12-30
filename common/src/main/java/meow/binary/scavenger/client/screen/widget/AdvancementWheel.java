package meow.binary.scavenger.client.screen.widget;

import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.EaseType;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.TransitionType;
import it.hurts.shatterbyte.shatterlib.client.particle.UIParticle;
import it.hurts.shatterbyte.shatterlib.util.ShatterColor;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.RunHistory;
import meow.binary.scavenger.client.particle.StarUIParticle;
import meow.binary.scavenger.client.screen.ScavengerWorldCreateScreen;
import meow.binary.scavenger.data.AdvancementEntry;
import meow.binary.scavenger.data.ScavengerSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static meow.binary.scavenger.Scavenger.CONFIG;

public class AdvancementWheel extends AbstractWheel {
    public static final Identifier MACHINE = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/advancement_machine.png");
    public static final Identifier MACHINE_BG = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/advancement_machine_bg.png");
    public static final Identifier SEPARATOR = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/advancement_separator.png");
    public static final Identifier ARROW_LEFT = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/left_ar.png");
    public static final Identifier ARROW_RIGHT = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/right_ar.png");

    public static final int WIDTH = 198;
    public static final int HEIGHT = 155;
    public static final int ENTRY_COUNT = 48;

    public static final int INNER_X = 15;
    public static final int INNER_Y = 48;
    public static final int INNER_WIDTH = 168;
    public static final int INNER_HEIGHT = 86;
    public static final int SLOT_HEIGHT = 43;

    List<AdvancementEntry> advancementList = new ArrayList<>();

    boolean shouldPlaySound;
    int lastSegment = -1;
    Tween finishingTween = Tween.create();

    public AdvancementWheel(int x, int y, ScavengerWorldCreateScreen screen) {
        super(x, y, WIDTH, HEIGHT, screen);
        this.refreshAdvancements();
    }

    private void refreshAdvancements() {
        List<AdvancementEntry> candidates = new ArrayList<>();
        Set<Identifier> completedAdvancements = CONFIG.gameplay.removeAdvancementAfterWin
                ? RunHistory.getCompletedTargets(ScavengerSavedData.GameType.ADVANCEMENT)
                : Set.of();

        for (AdvancementHolder holder : screen.getAvailableAdvancements()) {
            if (!CONFIG.gameplay.isAdvancementAllowed(holder.id())
                    || completedAdvancements.contains(holder.id())) {
                continue;
            }

            DisplayInfo display = holder.value().display().orElse(null);
            if (display == null || display.hidden()) {
                continue;
            }

            candidates.add(new AdvancementEntry(holder.id(), display.type(), display.title(), display.description(), display.icon().create()));
        }

        Collections.shuffle(candidates, screen.random);

        advancementList.clear();
        advancementList.addAll(candidates.subList(0, Math.min(ENTRY_COUNT, candidates.size())));
        this.lastSegment = -1;
        this.rotation = 0.5f;
    }

    @Override
    public void setRotation(float rotation) {
        int count = advancementList.size();
        if (count == 0) {
            this.rotation = rotation;
            return;
        }

        rotation %= count;
        if (rotation < 0) {
            rotation += count;
        }

        int currentSegment = Mth.floor(rotation);

        if (lastSegment != currentSegment) {
            lastSegment = currentSegment;
            shouldPlaySound = true;
            spawnArrowSparkles();
        }

        this.rotation = rotation;
    }

    private void spawnArrowSparkles() {
        float scale = CONFIG.wheels.scaleAdvancementWheel;
        float pivotX = this.getX() + this.width / 2f;
        float pivotY = this.getY() + this.height / 2f;
        float centerY = this.getY() + 95f;
        float leftX = this.getX() + 17f;
        float rightX = this.getX() + this.width - 18f;
        float leftY = centerY;
        float rightY = centerY;

        if (scale != 1f) {
            leftX = pivotX + (leftX - pivotX) * scale;
            rightX = pivotX + (rightX - pivotX) * scale;
            leftY = pivotY + (leftY - pivotY) * scale;
            rightY = pivotY + (rightY - pivotY) * scale;
        }

        leftX += xOffset;
        rightX += xOffset;
        leftY += yOffset;
        rightY += yOffset;

        spawnArrowSparkleBurst(leftX+4, leftY, 1f);
        spawnArrowSparkleBurst(rightX-4, rightY, -1f);
    }

    private void spawnArrowSparkleBurst(float originX, float originY, float directionSign) {
        for (int i = 0; i < 2; i++) {
            StarUIParticle particle = new StarUIParticle(
                    sparkleRandom.nextFloat(0.6f, 1.6f),
                    sparkleRandom.nextInt(9, 15),
                    originX + sparkleRandom.nextFloat(-3f, 3f),
                    originY + sparkleRandom.nextFloat(-5f, 5f),
                    UIParticle.Layer.SCREEN,
                    2
            );

            ShatterColor color = new ShatterColor(0xfff8e7b5);
            particle.setRenderPipeline(UIParticle.ADDITIVE_PIPELINE);
            particle.getTransform().setSize(new Vector2f(1, 1).mul(sparkleRandom.nextFloat(0.55f, 0.95f)));
            particle.getTransform().setRoll(sparkleRandom.nextFloat(-10f, 10f));
            particle.setGravity(0.38f);
            particle.setFriction(sparkleRandom.nextFloat(0.004f, 0.012f));
            particle.setRollVelocity(sparkleRandom.nextFloat(-0.35f, 0.35f));
            particle.setDirection(directionSign * sparkleRandom.nextFloat(0.32f, 0.7f), sparkleRandom.nextFloat(-0.5f, 1f));
            particle.setColors(color, color);
            particle.setScreen(this.screen);
            particle.getTransform().updateOldValues();
            particle.instantiate();
        }
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(xOffset, yOffset);

        if (CONFIG.wheels.scaleAdvancementWheel != 1f) {
            guiGraphics.pose().translate(this.getX()+this.width/2f, this.getY()+this.height/2f);
            guiGraphics.pose().scale(CONFIG.wheels.scaleAdvancementWheel);
            guiGraphics.pose().translate(-this.getX()-this.width/2f, -this.getY()-this.height/2f);
        }

        int innerX = this.getX() + INNER_X;
        int innerY = this.getY() + INNER_Y;
        int centerY = innerY + INNER_HEIGHT / 2;

        int bgX = innerX + (INNER_WIDTH - 171) / 2;
        int bgY = innerY + (INNER_HEIGHT - 92) / 2;
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE_BG, bgX, bgY, 0, 0, 171, 92, 171, 92);

        int count = advancementList.size();

        if (count > 0) {
            int baseIndex = (int) Math.floor(rotation);
            float fraction = rotation - baseIndex;
            float pixelOffset = fraction * SLOT_HEIGHT;

            guiGraphics.enableScissor(innerX, innerY, innerX + INNER_WIDTH, innerY + INNER_HEIGHT);

            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(0, pixelOffset);

            for (int i = -2; i <= 1; i++) {
                int index = Math.floorMod(-baseIndex + i, count);
                AdvancementEntry entry = advancementList.get(index);

                int centerX = this.getX() + this.width / 2;
                renderSlot(guiGraphics, font, entry, centerX, innerY + i * SLOT_HEIGHT, centerY, pixelOffset);
            }

            guiGraphics.pose().popMatrix();
            guiGraphics.disableScissor();
        }

        guiGraphics.fillGradient(innerX, innerY, innerX + INNER_WIDTH, innerY + 20, 0xaa533d31, 0x0);
        guiGraphics.fillGradient(innerX, innerY + INNER_HEIGHT - 20, innerX + INNER_WIDTH, innerY + INNER_HEIGHT, 0x0, 0xaa533d31);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE, this.getX(), this.getY(), 0, 0, this.width, this.height, this.width, this.height);
        float arrowTilt = getArrowTilt();
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX()+10, centerY-2);
        guiGraphics.pose().rotate(arrowTilt);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ARROW_LEFT, -7, -8, 0, 0, 21, 16, 21, 16);
        guiGraphics.pose().popMatrix();
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX() + this.width-9, centerY-2);
        guiGraphics.pose().rotate(-arrowTilt);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ARROW_RIGHT, -15, -8, 0, 0, 21, 16, 21, 16);
        guiGraphics.pose().popMatrix();

        Component title = Component.translatable("scavenger.advancement").withStyle(ChatFormatting.BOLD);
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX()+this.width/2f, this.getY()+23);
        guiGraphics.pose().scale(1.5f);
        guiGraphics.text(font, title, -font.width(title)/2, 0, 0xffEADBD0);
        guiGraphics.pose().popMatrix();

        guiGraphics.pose().popMatrix();
        renderReveal(guiGraphics);

        if (shouldPlaySound) {
            shouldPlaySound = false;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 2f));
        }
    }

    @Override
    protected boolean shouldRevealEntry() {
        return !CONFIG.wheels.removeAdvancementReveal;
    }

    @Override
    protected Component getCurrentEntryDescription() {
        AdvancementEntry entry = getCurrentEntry();
        return entry == null ? null : entry.description();
    }

    private void renderSlot(GuiGraphicsExtractor guiGraphics, Font font, AdvancementEntry entry,
                            int centerX, int slotY, int centerY, float pixelOffset) {
        float maxDist = SLOT_HEIGHT * 1.3f;
        float slotCenter = slotY + pixelOffset + SLOT_HEIGHT / 2f;
        float t = Mth.clamp(Math.abs(slotCenter - centerY) / maxDist, 0f, 1f);

        float factor = (float) Math.cos(t * Math.PI / 2f);
        factor = 0.5f + factor * 0.5f;
        float xScale = 0.95f + factor * 0.1f;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(centerX, slotY + (slotCenter > centerY ? 0 : SLOT_HEIGHT * (1 - factor)));
        guiGraphics.pose().scale(xScale, factor);

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/advancement_machine_slot.png"), -INNER_WIDTH/2+3, 1, 0, 0, 168, 36, 168, 36);

        int itemX = -INNER_WIDTH/2+16;
        int itemY = (SLOT_HEIGHT - 5)/2-8;
        //guiGraphics.fill(itemX-1, itemY-1, itemX+17, itemY+17,0xff916135);
        guiGraphics.item(entry.icon(), itemX, itemY);
        Component title = entry.name().copy().withStyle(ChatFormatting.BOLD);
        List<FormattedCharSequence> lines = font.split(title, INNER_WIDTH - 60);
        int startY = (SLOT_HEIGHT - 3 - font.lineHeight) / 2 - (font.lineHeight * (lines.size() - 1)) / 2;
        for (FormattedCharSequence line : lines) {
            guiGraphics.text(
                    font,
                    line,
                    -INNER_WIDTH/2+48,
                    startY,
                    0xff491825,
                    false
            );
            startY += font.lineHeight;
        }

        guiGraphics.pose().popMatrix();

        int sepY = slotY + SLOT_HEIGHT - 6;
        float sepCenter = sepY + pixelOffset + 4;

        float sepT = Mth.clamp(Math.abs(sepCenter - centerY) / maxDist, 0f, 1f);

        float sepFactor = (float) Math.cos(sepT * Math.PI / 2f);
        sepFactor = 0.5f + sepFactor * 0.5f;

        float sepXScale = 0.95f + sepFactor * 0.1f;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(
                centerX,
                sepY + (sepCenter > centerY ? -8 * (1 - sepFactor) : 8 * (1 - sepFactor))
        );
        guiGraphics.pose().scale(sepXScale, sepFactor);

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, SEPARATOR, -84, 0, 0, 0, 168, 8, 168, 8);

        guiGraphics.pose().popMatrix();
    }

    @Override
    protected void configureSpinTween(Tween tween) {
        finishingTween.kill();

        if (advancementList.isEmpty()) {
            tween.tweenInterval(0.25d);
            tween.tweenRunnable(() -> Minecraft.getInstance().submit(this::finishSpin));
            return;
        }

        tween.setTransitionType(TransitionType.QUAD);
        tween.setEase(EaseType.EASE_OUT);
        tween.tweenMethod(this::setRotation, rotation, rotation + screen.random.nextFloat(advancementList.size(), advancementList.size()*2), CONFIG.wheels.advancementRollTime + 0.05d);
        tween.parallel().tweenRunnable(() -> {
            tween.kill();
            finishingTween.kill();
            finishingTween = Tween.create();
            finishingTween.setTransitionType(TransitionType.BACK);
            finishingTween.setEase(EaseType.EASE_OUT);
            finishingTween.tweenRunnable(() -> Minecraft.getInstance().submit(this::finishSpin));
            finishingTween.tweenMethod(this::setRotation, rotation, Mth.floor(rotation) + 0.5f, 0.5d);
            finishingTween.start();
        }).setDelay(Scavenger.CONFIG.wheels.advancementRollTime);
    }

    @Override
    protected void clearSelection() {
        screen.setFirstWheelReady(false);
    }

    @Override
    protected void applySelection() {
        AdvancementEntry entry = getCurrentEntry();
        if (entry != null) {
            screen.setChosenAdvancement(entry.id());
        }
    }

    private AdvancementEntry getCurrentEntry() {
        if (lastSegment < 0 || advancementList.isEmpty()) {
            return null;
        }

        return advancementList.get(Math.floorMod(-lastSegment, advancementList.size()));
    }

    private float getArrowTilt() {
        float segmentFraction = rotation - Mth.floor(rotation);
        return (Math.max(0.65f, segmentFraction * (float) (Math.PI / 4d)) - 0.65f) * 2f;
    }

    @Override
    protected ItemStack getCurrentEntryStack() {
        AdvancementEntry entry = getCurrentEntry();
        return entry == null ? ItemStack.EMPTY : entry.icon();
    }

    @Override
    protected Component getCurrentEntryName() {
        AdvancementEntry entry = getCurrentEntry();
        return entry == null ? Component.empty() : entry.name();
    }
}
