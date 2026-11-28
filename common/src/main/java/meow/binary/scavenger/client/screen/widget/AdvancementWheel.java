package meow.binary.scavenger.client.screen.widget;

import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import meow.binary.scavenger.client.screen.ScavengerWorldCreateScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class AdvancementWheel extends AbstractWheel {
    public static final int WIDTH = 198;
    public static final int HEIGHT = 155;

    public AdvancementWheel(int x, int y, ScavengerWorldCreateScreen screen) {
        super(x, y, WIDTH, HEIGHT, screen);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(xOffset, yOffset);
        guiGraphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, 0xffff0000);
        guiGraphics.pose().popMatrix();
    }

    @Override
    protected void configureSpinTween(Tween tween) {
        tween.tweenInterval(0.5d);
        tween.tweenRunnable(() -> Minecraft.getInstance().submit(this::finishSpin));
    }

    @Override
    protected void clearSelection() {
        // TODO: clear the chosen advancement
    }

    @Override
    protected void applySelection() {
        // TODO: hand the chosen advancement to the screen
    }

    @Override
    protected ItemStack getCurrentEntryStack() {
        return ItemStack.EMPTY;
    }

    @Override
    protected Component getCurrentEntryName() {
        return Component.empty();
    }

    @Override
    public void setRotation(float rotation) {
        this.rotation = rotation;
    }
}
