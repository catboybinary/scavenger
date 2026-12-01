package meow.binary.scavenger.client.screen.widget;

import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.screen.ScavengerWorldCreateScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import org.joml.Vector2d;
import org.joml.Vector2f;
import org.joml.Vector2i;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MobWheel extends AbstractWheel {
    public static final int WIDTH = 132;
    public static final int HEIGHT = 186;

    public static final int INNER_X = 10;
    public static final int INNER_Y = 22;
    public static final int INNER_WIDTH = 112;
    public static final int INNER_HEIGHT = 97;

    public static final Identifier MACHINE = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/mob_machine.png");
    private Random shakeRandom = new Random();
    private float shakeAmplitude;

    List<Ball> balls = new ArrayList<>();

    public MobWheel(int x, int y, ScavengerWorldCreateScreen screen) {
        super(x, y, WIDTH, HEIGHT, screen);
        this.initBalls();
    }

    private void initBalls() {
        balls.add(new Ball(50, 50));
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(xOffset, yOffset);

        if (shakeAmplitude > 0.05) {
            Vector2d vec2 = new Vector2d(shakeRandom.nextFloat(-shakeAmplitude, shakeAmplitude), shakeRandom.nextFloat(-shakeAmplitude, shakeAmplitude));
            vec2.normalize(shakeAmplitude);
            guiGraphics.pose().translate((float) vec2.x, (float) vec2.y);
        }
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE, this.getX(), this.getY(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

        // BALLS
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX()+INNER_X, this.getY()+INNER_Y);
        for (Ball ball : balls) {
            ball.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
        }
        guiGraphics.pose().popMatrix();

        guiGraphics.pose().popMatrix();
    }

    @Override
    public void tick() {
        balls.forEach(Ball::tick);
    }

    @Override
    protected void configureSpinTween(Tween tween) {
        tween.tweenMethod(this::setShakeAmplitude, 0f, 1f, 0.1);
        tween.tweenInterval(1d);
        tween.tweenMethod(this::setShakeAmplitude, 1f, 0f, 0.3);
        tween.tweenRunnable(() -> Minecraft.getInstance().submit(this::finishSpin));
    }

    @Override
    protected void clearSelection() {
        // TODO: clear the chosen mob
    }

    @Override
    protected void applySelection() {
        // TODO: hand the chosen mob to the screen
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

    private void setShakeAmplitude(float shakeAmplitude) {
        this.shakeAmplitude = shakeAmplitude;
    }

    public class Ball {
        public static final Identifier TEST_BALL = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/balls/test_ball.png");

        public static final float GRAVITY = 0.34f;

        private float oX;
        private float oY;

        private final Vector2f position = new Vector2f();
        private final Vector2f velocity = new Vector2f();
        private float rotation;
        private final Vector2i dimensions = new Vector2i(31, 31);

        private boolean valid = true;

        public Ball(float x, float y) {
            position.set(x, y);
            this.updateOldPos();
        }

        private void updateOldPos() {
            oX = position.x;
            oY = position.y;
        }

        public Vector2f getPosition() {
            return position;
        }

        public Vector2f getVelocity() {
            return velocity;
        }

        public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(Mth.lerp(partialTick, oX, position.x), Mth.lerp(partialTick, oY, position.y));
            guiGraphics.pose().translate(dimensions.x/2, dimensions.y/2);
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEST_BALL, -dimensions.x/2, -dimensions.y/2, 0, 0, dimensions.x, dimensions.y, dimensions.x, dimensions.y);
            guiGraphics.pose().popMatrix();
        }

        public void tick() {
            this.updateOldPos();
            position.add(velocity);
            velocity.add(0, GRAVITY);
        }

        public void invalidate() {
            this.valid = false;
        }

        public boolean isInvalid() {
            return !valid;
        }
    }
}
