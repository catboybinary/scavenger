package meow.binary.scavenger.client.screen.widget;

import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.EaseType;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.TransitionType;
import it.hurts.shatterbyte.shatterlib.platform.ShatterLibServices;
import it.hurts.shatterbyte.shatterlib.util.ShatterColor;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.screen.ScavengerWorldCreateScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Random;

public abstract class AbstractWheel extends AbstractWidget {
    protected static final Identifier SHADOW = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/shadow.png");

    protected final ScavengerWorldCreateScreen screen;
    protected final Random sparkleRandom = new Random();
    protected final Random confettiRandom = new Random();

    protected Tween rotationTween = Tween.create();
    protected Tween scaleTween = Tween.create();

    protected float xOffset;
    protected float yOffset;
    protected float darken;
    protected float rotation;
    protected float revealProgress;

    protected boolean isDone;
    protected boolean rolling;

    protected AbstractWheel(int x, int y, int width, int height, ScavengerWorldCreateScreen screen) {
        super(x, y, width, height, Component.empty());
        this.screen = screen;
    }

    public void setxOffset(float xOffset) {
        this.xOffset = xOffset;
    }

    public float getyOffset() {
        return yOffset;
    }

    public void setyOffset(float yOffset) {
        this.yOffset = yOffset;
    }

    public void setDarken(float darken) {
        this.darken = darken;
    }

    public float getRevealProgress() {
        return revealProgress;
    }

    public void setRevealProgress(float revealProgress) {
        this.revealProgress = revealProgress;
    }

    public boolean isRevealing() {
        return revealProgress > 0.05f;
    }

    /**
     * Hides the reveal popup. The reveal stays on screen after a spin until this is called, which
     * normally happens when the player presses the Next button.
     */
    public void hideReveal() {
        if (!isRevealing()) {
            revealProgress = 0f;
            return;
        }

        scaleTween.kill();
        scaleTween = Tween.create();
        scaleTween.setTransitionType(TransitionType.CUBIC);
        scaleTween.tweenMethod(this::setRevealProgress, revealProgress, 0f, 0.25d).setEaseType(EaseType.EASE_IN);
        scaleTween.start();
    }

    public boolean isDone() {
        return isDone;
    }

    public boolean isRolling() {
        return rolling;
    }

    public boolean trySpin() {
        if ((isDone || rolling) && !ShatterLibServices.platform().isDevelopmentEnvironment()) {
            return false;
        }

        isDone = false;
        rolling = true;
        darken = 0f;

        scaleTween.kill();
        scaleTween = Tween.create();
        scaleTween.tweenMethod(this::setRevealProgress, 0f, 0f, 0);
        scaleTween.start();

        clearSelection();

        rotationTween.kill();
        rotationTween = Tween.create();
        configureSpinTween(rotationTween);
        rotationTween.start();
        return true;
    }

    /**
     * Adds the rotation/reveal steps for this wheel to the given tween. The tween must eventually
     * call {@link #finishSpin()} (usually through a runnable step) so the wheel stops rolling.
     */
    protected abstract void configureSpinTween(Tween tween);

    /**
     * Called when a new spin starts, so the previous selection is cleared.
     */
    protected abstract void clearSelection();

    /**
     * Called when a spin finishes, so the rolled entry can be handed to the screen.
     */
    protected abstract void applySelection();

    protected abstract ItemStack getCurrentEntryStack();

    protected abstract Component getCurrentEntryName();

    public abstract void setRotation(float rotation);

    /**
     * Whether the floating icon/name popup should be shown when a spin finishes. Wheels without a
     * single item-like entry (such as the modifier wheel) can disable it.
     */
    protected boolean shouldRevealEntry() {
        return !Scavenger.CONFIG.wheels.removeItemReveal;
    }

    protected void finishSpin() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VAULT_OPEN_SHUTTER, 1f));
        isDone = true;
        rolling = false;
        applySelection();

        if (shouldRevealEntry() && hasRevealEntry()) {
            revealEntry();
        }
    }

    /**
     * Whether there is a selected entry worth showing in the reveal popup.
     */
    protected boolean hasRevealEntry() {
        return !getCurrentEntryName().getString().isEmpty();
    }

    /**
     * Optional second line of text shown below the entry name in the reveal popup. Wheels can
     * override this to show extra information, such as an advancement description.
     */
    protected Component getCurrentEntryDescription() {
        return null;
    }

    protected void revealEntry() {
        scaleTween.kill();
        scaleTween = Tween.create();
        configureRevealTween(scaleTween);
        scaleTween.start();
    }

    protected void configureRevealTween(Tween tween) {
        tween.setTransitionType(TransitionType.CUBIC);
        tween.tweenMethod(this::setRevealProgress, 0f, 1f, 0.75d).setEaseType(EaseType.EASE_OUT);
    }

    protected void renderReveal(GuiGraphicsExtractor guiGraphics) {
        if (revealProgress <= 0.05f || !hasRevealEntry()) {
            return;
        }

        guiGraphics.pose().pushMatrix();
        ShatterColor color = new ShatterColor(0x88000000);
        guiGraphics.fill(0, 0, screen.width, screen.height, color.multiply(1,1,1, revealProgress).getARGB());
        Font font = Minecraft.getInstance().font;
        ItemStack stack = getCurrentEntryStack();
        guiGraphics.pose().translate(this.width / 2f + this.getX(), this.height / 2f + this.getY());
        guiGraphics.pose().scale(revealProgress * 3);
        guiGraphics.item(stack, -8, -8);
        Component name = getCurrentEntryName();
        List<FormattedCharSequence> list = font.split(name, 192 / 2);
        guiGraphics.pose().scale(0.5f);
        int y = 20;
        for (FormattedCharSequence sequence : list) {
            guiGraphics.text(font, sequence, -font.width(sequence) / 2, y, 0xffffffff, true);
            y += 10;
        }
        Component description = getCurrentEntryDescription();
        if (description != null && !description.getString().isEmpty()) {
            guiGraphics.pose().scale(0.66f);
            y = (int) (y * 1.5f) + 4;
            for (FormattedCharSequence sequence : font.split(description, 192)) {
                guiGraphics.text(font, sequence, -font.width(sequence) / 2, y, 0xffffffff, true);
                y += 9;
            }
        }
        guiGraphics.pose().popMatrix();
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean isDoubleClick) {
        super.onClick(event, isDoubleClick);
        this.trySpin();
    }

    public void tick() {

    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
    }
}
