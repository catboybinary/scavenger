package meow.binary.scavenger.client.screen.widget;

import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.EaseType;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.TransitionType;
import it.hurts.shatterbyte.shatterlib.client.particle.UIParticle;
import it.hurts.shatterbyte.shatterlib.util.ShatterColor;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.particle.StarUIParticle;
import meow.binary.scavenger.client.screen.ScavengerWorldCreateScreen;
import meow.binary.scavenger.data.ScavengerSavedData;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;

public class ModifierWheel extends AbstractWheel {
    public static final Identifier SEPARATOR = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/separator.png");
    public static final Identifier MACHINE = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/machine.png");
    public static final Identifier MACHINE_BG = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/machine_bg.png");
    public static final Identifier ARROW_LEFT = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/left_ar.png");
    public static final Identifier ARROW_RIGHT = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/right_ar.png");

    public static final int SLOT_HEIGHT = 47;

    private List<Identifier> modifiers = List.of();
    private List<Identifier> modifiersReversed = List.of();

    boolean shouldPlaySound;
    int lastSegment = -1;
    Tween finishingTween = Tween.create();

    public ModifierWheel(int x, int y, int width, int height, ScavengerWorldCreateScreen screen) {
        super(x, y, width, height, screen);
        this.refreshModifiers();
    }

    public void refreshModifiers() {
        List<Identifier> filteredModifiers = new ArrayList<>(Modifiers.getIds().stream()
                .filter(id -> !Scavenger.CONFIG.gameplay.modifierBlacklist.contains(id))
                .toList());

        if (screen.getChosenItem() == Items.DRAGON_EGG && screen.getGameType().equals(ScavengerSavedData.GameType.ITEM) || screen.getGameType().equals(ScavengerSavedData.GameType.ADVANCEMENT)) {
            filteredModifiers.remove(Modifiers.TWICE.getId());
            filteredModifiers.remove(Modifiers.THRICE.getId());
        }

        this.modifiers = List.copyOf(filteredModifiers);
        this.modifiersReversed = modifiers.reversed();
        this.lastSegment = -1;
        this.rotation = 0.5f;
    }

    public int getModifierCount() {
        return modifiers.size();
    }

    public Identifier getSingleModifierOrNone() {
        if (modifiers.size() == 1) {
            return modifiers.getFirst();
        }

        return Modifiers.NONE.getId();
    }

    @Override
    public void setRotation(float rotation) {
        int count = modifiers.size();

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
        float scale = Scavenger.CONFIG.wheels.scaleModifierWheel;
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

        if (Scavenger.CONFIG.wheels.scaleModifierWheel != 1f) {
            guiGraphics.pose().translate(this.getX()+this.width/2f, this.getY()+this.height/2f);
            guiGraphics.pose().scale(Scavenger.CONFIG.wheels.scaleModifierWheel);
            guiGraphics.pose().translate(-this.getX()-this.width/2f, -this.getY()-this.height/2f);
        }

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE_BG, this.getX(), this.getY(), 0, 0, this.width, this.height, this.width, this.height);

        int count = modifiers.size();

        int baseIndex = (int)Math.floor(rotation);
        float fraction = rotation - baseIndex;

        float pixelOffset = fraction * SLOT_HEIGHT;

        guiGraphics.enableScissor(this.getX() + 16, this.getY() + 50, this.getX() + 184, this.getY() + 140);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(0, pixelOffset);

        int centerY = this.getY() + 95;

        for (int i = -2; i <= 1; i++) {
            int index = Math.floorMod(-baseIndex + i, count);
            Identifier modifier = modifiersReversed.get(index);

            int y = 50 + i * SLOT_HEIGHT;
            int centerX = this.getX() + this.width / 2;

            float slotCenter = this.getY() + y + pixelOffset + SLOT_HEIGHT / 2f;

            float distance = Math.abs(slotCenter - centerY);

            float maxDist = SLOT_HEIGHT * 1.3f;
            float t = Mth.clamp(distance / maxDist, 0f, 1f);

            float factor = (float)Math.cos(t * Math.PI / 2f);
            factor = 0.5f + factor * 0.5f;
            float xScale = 0.95f + factor * 0.1f;

            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(centerX, this.getY() + y + (slotCenter > centerY ? 0 : SLOT_HEIGHT * (1 - factor)));
            guiGraphics.pose().scale(xScale, factor);

            Component name = Modifiers.getName(modifier).withStyle(ChatFormatting.BOLD);
            Component description = Modifiers.getDescription(modifier);


            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(- font.width(name) / 2f, 11);
            guiGraphics.text(
                    font,
                    name,
                     0,
                     0,
                     0xff491825,
                    false
            );
            guiGraphics.pose().popMatrix();

            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(
                    - font.width(description) * 0.75f / 2f,
                    23
            );
            guiGraphics.pose().scale(0.75f);

            guiGraphics.text(font, description, 0, 0, 0xff61322e, false);
            guiGraphics.pose().popMatrix();
            guiGraphics.pose().popMatrix();

            int sepY = 50 + i * SLOT_HEIGHT + SLOT_HEIGHT - 6;
            float sepCenter = this.getY() + sepY + pixelOffset + 4;

            float sepDistance = Math.abs(sepCenter - centerY);
            float sepT = Mth.clamp(sepDistance / maxDist, 0f, 1f);

            float sepFactor = (float)Math.cos(sepT * Math.PI / 2f);
            sepFactor = 0.5f + sepFactor * 0.5f;

            float sepXScale = 0.95f + sepFactor * 0.1f;

            guiGraphics.pose().pushMatrix();

            guiGraphics.pose().translate(
                    centerX,
                    this.getY() + sepY + (sepCenter > centerY ? -8 * (1 - sepFactor) : 8 * (1 - sepFactor))
            );

            guiGraphics.pose().scale(sepXScale, sepFactor);

            guiGraphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    SEPARATOR,
                    -84,
                    0,
                    0,
                    0,
                    168,
                    8,
                    168,
                    8
            );

            guiGraphics.pose().popMatrix();
        }

        guiGraphics.pose().popMatrix();


        guiGraphics.fillGradient(this.getX() + 16, this.getY() + 50, this.getX() + 192, this.getY() + 70, 0xaa59443c, 0x0);
        guiGraphics.fillGradient(this.getX() + 16, this.getY() + 120, this.getX() + 192, this.getY() + 140, 0x0, 0xaa59443c);
        guiGraphics.disableScissor();

        //guiGraphics.hLine(this.getX(), this.getX()+this.width, this.getY() + 80, 0xffff0000);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE, this.getX(), this.getY(), 0, 0, this.width, this.height, this.width, this.height);
        float arrowTilt = getArrowTilt();
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX() + 9, centerY);
        guiGraphics.pose().rotate(arrowTilt);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ARROW_LEFT, -7, -8, 0, 0, 21, 16, 21, 16);
        guiGraphics.pose().popMatrix();
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX() + this.width - 8, centerY);
        guiGraphics.pose().rotate(-arrowTilt);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ARROW_RIGHT, -15, -8, 0, 0, 21, 16, 21, 16);
        guiGraphics.pose().popMatrix();

        Component title = Component.translatable("scavenger.modifier").withStyle(ChatFormatting.BOLD);
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX()+this.width/2f-font.width(title), this.getY()+16);
        guiGraphics.pose().scale(2);
        guiGraphics.text(font, title, 0, 0, 0xffEADBD0);
        guiGraphics.pose().popMatrix();
        //guiGraphics.drawString(font, this.getCurrentModifier().getPath(), this.getX() + this.width, this.getY(), 0xffffffff, true);

        guiGraphics.pose().popMatrix();

        if (shouldPlaySound) {
            shouldPlaySound = false;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 2f));
        }
    }

    @Override
    protected void configureSpinTween(Tween tween) {
        finishingTween.kill();
        tween.setTransitionType(TransitionType.QUAD);
        tween.setEase(EaseType.EASE_OUT);
        tween.tweenMethod(this::setRotation, rotation, rotation + screen.random.nextFloat(modifiers.size()/2, modifiers.size()+modifiers.size()/2), Scavenger.CONFIG.wheels.modifierRollTime+0.05d);
        tween.parallel().tweenRunnable(() -> {
            tween.kill();
            finishingTween.kill();
            finishingTween = Tween.create();
            finishingTween.setTransitionType(TransitionType.BACK);
            finishingTween.setEase(EaseType.EASE_OUT);
            finishingTween.tweenRunnable(() -> Minecraft.getInstance().submit(this::finishSpin));
            finishingTween.tweenMethod(this::setRotation, rotation, Mth.floor(rotation)+0.5f, 0.5d);
            finishingTween.start();
        }).setDelay(Scavenger.CONFIG.wheels.modifierRollTime);
    }

    @Override
    protected void clearSelection() {
        screen.createWidget.active = false;
    }

    @Override
    protected void applySelection() {
        screen.setChosenModifier(getCurrentModifier());
    }

    @Override
    protected boolean shouldRevealEntry() {
        return false;
    }

    @Override
    protected ItemStack getCurrentEntryStack() {
        return ItemStack.EMPTY;
    }

    @Override
    protected Component getCurrentEntryName() {
        return Modifiers.getName(getCurrentModifier());
    }

    private float getArrowTilt() {
        float segmentFraction = rotation - Mth.floor(rotation);
        return (Math.max(0.65f, segmentFraction * (float) (Math.PI / 4d)) - 0.65f) * 2f;
    }

    private Identifier getCurrentModifier() {
        if (lastSegment >= 0 && lastSegment < modifiers.size()) {
            int index = Math.floorMod(lastSegment - 1, modifiers.size());
            return modifiers.get(index);
        }

        return Modifiers.NONE.getId();
    }
}
