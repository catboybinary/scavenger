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
import org.joml.Vector2d;
import org.joml.Vector2f;
import org.joml.Vector2i;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MobWheel extends AbstractWheel {
    public static final int WIDTH = 132;
    public static final int HEIGHT = 181;

    public static final int INNER_X = 8;
    public static final int INNER_Y = 20;
    public static final int INNER_WIDTH = 116;
    public static final int INNER_HEIGHT = 101;

    public static final Identifier MACHINE = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/mob_machine.png");
    public static final Identifier MACHINE_TOP = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/mob_machine_top.png");

    private static final float MIN_BOUNCINESS = 0.5f;
    private static final float MAX_BOUNCINESS = 1.5f;

    private Random shakeRandom = new Random();
    private float shakeAmplitude;

    List<Ball> balls = new ArrayList<>();

    public MobWheel(int x, int y, ScavengerWorldCreateScreen screen) {
        super(x, y, WIDTH, HEIGHT, screen);
        this.initBalls();
    }

    private void initBalls() {
        // A handful of test balls so they can bump into each other while the machine shakes.
        float[][] startPositions = {
                {2, 2}, {41, 2}, {80, 2},
                {2, 35}, {41, 35}, {80, 35}
        };

        for (float[] startPosition : startPositions) {
            balls.add(new Ball(startPosition[0], startPosition[1], Ball.getRandomBall(shakeRandom)));
        }
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(xOffset, yOffset);
        float realPartialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);

        Vector2f vec2 = new Vector2f(0, 0);
        if (shakeAmplitude > 0.05) {
            vec2.set(shakeRandom.nextFloat(-shakeAmplitude, shakeAmplitude), shakeRandom.nextFloat(-shakeAmplitude, shakeAmplitude));
            vec2.normalize(shakeAmplitude);
            guiGraphics.pose().translate(vec2.x, vec2.y);
        }
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE, this.getX(), this.getY(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

        // BALLS
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX()+INNER_X, this.getY()+INNER_Y);
        guiGraphics.pose().translate(-vec2.x*0.5f, -vec2.y*0.5f);
        for (Ball ball : balls) {
            ball.extractRenderState(guiGraphics, mouseX, mouseY, realPartialTick);
        }
        guiGraphics.pose().popMatrix();

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE_TOP, this.getX(), this.getY(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

        guiGraphics.pose().popMatrix();
    }

    @Override
    public void tick() {
        for (Ball ball : balls) {
            ball.tick(this.shakeAmplitude);
        }

        for (Ball ball : balls) {
            ball.constrainToBounds();
        }

        this.resolveBallCollisions();

        for (Ball ball : balls) {
            ball.constrainToBounds();
        }
    }

    private void resolveBallCollisions() {
        float bounciness = this.getBounciness();

        for (int i = 0; i < balls.size(); i++) {
            Ball a = balls.get(i);

            for (int j = i + 1; j < balls.size(); j++) {
                Ball b = balls.get(j);

                Vector2f positionA = a.getPosition();
                Vector2f positionB = b.getPosition();
                Vector2f velocityA = a.getVelocity();
                Vector2f velocityB = b.getVelocity();

                float radiusA = a.getRadius();
                float radiusB = b.getRadius();
                float centerAX = positionA.x + radiusA;
                float centerAY = positionA.y + radiusA;
                float centerBX = positionB.x + radiusB;
                float centerBY = positionB.y + radiusB;

                float dx = centerBX - centerAX;
                float dy = centerBY - centerAY;
                float distanceSquared = dx * dx + dy * dy;
                float minimumDistance = radiusA + radiusB;

                if (distanceSquared >= minimumDistance * minimumDistance || distanceSquared <= 1.0e-6f) {
                    continue;
                }

                float distance = (float) Math.sqrt(distanceSquared);
                float normalX = dx / distance;
                float normalY = dy / distance;
                float overlap = minimumDistance - distance;

                // Separate the balls so they stop overlapping.
                positionA.x -= normalX * overlap * 0.5f;
                positionA.y -= normalY * overlap * 0.5f;
                positionB.x += normalX * overlap * 0.5f;
                positionB.y += normalY * overlap * 0.5f;

                float relativeX = velocityB.x - velocityA.x;
                float relativeY = velocityB.y - velocityA.y;
                float velocityAlongNormal = relativeX * normalX + relativeY * normalY;

                if (velocityAlongNormal > 0f) {
                    continue;
                }

                float impulse = -(1f + bounciness) * velocityAlongNormal * 0.5f;
                velocityA.x -= normalX * impulse;
                velocityA.y -= normalY * impulse;
                velocityB.x += normalX * impulse;
                velocityB.y += normalY * impulse;
            }
        }
    }

    @Override
    protected void configureSpinTween(Tween tween) {
        tween.tweenMethod(this::setShakeAmplitude, 0f, 1f, 0.1);
        tween.tweenInterval(4.5d);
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

    /**
     * Restitution used by every bounce. It rises with the shake amplitude, so the balls are
     * sluggish while the machine is still and ricochet off the walls and each other while it shakes.
     */
    private float getBounciness() {
        return Mth.lerp(Mth.clamp(this.shakeAmplitude, 0f, 1f), MIN_BOUNCINESS, MAX_BOUNCINESS);
    }

    public class Ball {
        private static final float GRAVITY = 0.34f;
        private static final float DRAG = 0.99f;
        private static final float MAX_SPEED = 5f;
        private static final float SHAKE_JITTER = 0.18f;
        private static final float SHAKE_SPIN = 4f;
        private static final float SWIRL_ACCELERATION = 0.3f;
        private static final float SWIRL_SPIN = 1.5f;

        private float oX;
        private float oY;
        private float oRotation;

        private final Vector2f position = new Vector2f();
        private final Vector2f velocity = new Vector2f();
        private float rotation;
        private float angularVelocity;
        private final Vector2i dimensions = new Vector2i(31, 31);

        private Identifier ballTexture;

        private boolean valid = true;

        public Ball(float x, float y, Identifier ballTexture) {
            this.ballTexture = ballTexture;
            position.set(x, y);
            this.updateOldPos();
        }

        private void updateOldPos() {
            oX = position.x;
            oY = position.y;
            oRotation = rotation;
        }

        public Vector2f getPosition() {
            return position;
        }

        public Vector2f getVelocity() {
            return velocity;
        }

        public float getRadius() {
            return dimensions.x * 0.5f;
        }

        public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(Mth.lerp(partialTick, oX, position.x), Mth.lerp(partialTick, oY, position.y));
            guiGraphics.pose().translate(dimensions.x/2, dimensions.y/2);
            guiGraphics.pose().rotate(Mth.lerp(partialTick, oRotation, rotation) * Mth.DEG_TO_RAD);
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ballTexture, -dimensions.x/2, -dimensions.y/2, 0, 0, dimensions.x, dimensions.y, dimensions.x, dimensions.y);
            guiGraphics.pose().popMatrix();
        }

        public void tick(float shakeAmplitude) {
            this.updateOldPos();

            this.velocity.y += GRAVITY;

            if (shakeAmplitude > 0.05f) {
                float jitter = SHAKE_JITTER * shakeAmplitude;
                this.velocity.x += (shakeRandom.nextFloat() * 2f - 1f) * jitter;
                this.velocity.y += (shakeRandom.nextFloat() * 2f - 1f) * jitter;
                this.applySwirl(shakeAmplitude);
            }

            this.velocity.mul(DRAG);

            float speedSquared = this.velocity.lengthSquared();
            if (speedSquared > MAX_SPEED * MAX_SPEED) {
                this.velocity.normalize(MAX_SPEED);
            }

            this.position.add(this.velocity);
            this.updateRotation(shakeAmplitude);
        }

        /**
         * Adds a small counter-clockwise tangential push around the center of the machine, so the
         * whole set of balls slowly swirls while the machine is being shaken.
         */
        private void applySwirl(float shakeAmplitude) {
            float centerX = INNER_WIDTH * 0.5f;
            float centerY = INNER_HEIGHT * 0.5f;
            float dx = (position.x + this.getRadius()) - centerX;
            float dy = (position.y + this.getRadius()) - centerY;
            float distanceSquared = dx * dx + dy * dy;

            if (distanceSquared <= 1.0e-4f) {
                return;
            }

            // In screen space y grows downwards, so (dy, -dx) is the counter-clockwise tangent.
            float distance = (float) Math.sqrt(distanceSquared);
            float acceleration = SWIRL_ACCELERATION * shakeAmplitude;
            this.velocity.x += (dy / distance) * acceleration;
            this.velocity.y += (-dx / distance) * acceleration;
        }

        private void updateRotation(float shakeAmplitude) {
            // Rolling: spin follows horizontal motion, so the ball visibly rolls as it travels.
            float rollSpin = (this.velocity.x / this.getRadius()) * Mth.RAD_TO_DEG;
            this.angularVelocity = Mth.lerp(0.35f, this.angularVelocity, rollSpin);

            // The shaking adds some random spin so the balls tumble while they bounce around,
            // with a small counter-clockwise bias (negative because positive angles are clockwise
            // in screen space).
            if (shakeAmplitude > 0.05f) {
                this.angularVelocity += (shakeRandom.nextFloat() * 2f - 1f) * SHAKE_SPIN * shakeAmplitude;
                this.angularVelocity -= SWIRL_SPIN * shakeAmplitude;
            }

            this.rotation += this.angularVelocity;
        }

        public void constrainToBounds() {
            float bounciness = MobWheel.this.getBounciness();
            float maxX = INNER_WIDTH - dimensions.x;
            float maxY = INNER_HEIGHT - dimensions.y;

            if (position.x < 0f) {
                position.x = 0f;
                if (velocity.x < 0f) {
                    velocity.x = -velocity.x * bounciness;
                }
            } else if (position.x > maxX) {
                position.x = maxX;
                if (velocity.x > 0f) {
                    velocity.x = -velocity.x * bounciness;
                }
            }

            if (position.y < 0f) {
                position.y = 0f;
                if (velocity.y < 0f) {
                    velocity.y = -velocity.y * bounciness;
                }
            } else if (position.y > maxY) {
                position.y = maxY;
                if (velocity.y > 0f) {
                    velocity.y = -velocity.y * bounciness;
                }
                // A little floor friction helps the balls settle when they are not being shaken.
                velocity.x *= 0.92f;
            }
        }

        public void invalidate() {
            this.valid = false;
        }

        public boolean isInvalid() {
            return !valid;
        }

        private static Identifier getRandomBall(Random random) {
            return Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/balls/ball_"+random.nextInt(1,4)+".png");
        }
    }
}
