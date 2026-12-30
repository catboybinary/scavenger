package meow.binary.scavenger.client.screen.widget;

import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.EaseType;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.TransitionType;
import it.hurts.shatterbyte.shatterlib.client.particle.UIParticle;
import it.hurts.shatterbyte.shatterlib.util.RenderUtils;
import it.hurts.shatterbyte.shatterlib.util.ShatterColor;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.RunHistory;
import meow.binary.scavenger.client.particle.LidUIParticle;
import meow.binary.scavenger.client.screen.ScavengerWorldCreateScreen;
import meow.binary.scavenger.data.ScavengerSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.joml.Vector2f;
import org.joml.Vector2i;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static meow.binary.scavenger.Scavenger.CONFIG;

public class MobWheel extends AbstractWheel {
    public static final int WIDTH = 132;
    public static final int HEIGHT = 181;

    public static final int INNER_X = 8;
    public static final int INNER_Y = 20;
    public static final int INNER_WIDTH = 116;
    public static final int INNER_HEIGHT = 98;

    public static final Identifier MACHINE = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/mob_machine.png");
    public static final Identifier MACHINE_TOP = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/mob_machine_top.png");
    public static final Identifier MACHINE_THINGY = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/mob_machine_thingy.png");
    public static final Identifier BIG_BALLS = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/big_balls.png");
    public static final SoundEvent BALL_HIT = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "ball"));

    private static final float MIN_BOUNCINESS = 0.5f;
    private static final float MAX_BOUNCINESS = 1.25f;
    private static final int BALL_COUNT = 7;
    private static final float MIN_HIT_SPEED = 1f;
    private static final int WHEEL_HIT_COOLDOWN_TICKS = 1;
    private static final int BALL_HIT_COOLDOWN_TICKS = 1;

    private Random shakeRandom = new Random();
    private float shakeAmplitude;
    private float thingyRot = 0f;
    private int hitSoundCooldown;

    List<Ball> balls = new ArrayList<>();
    List<Ball> shadowBalls = new ArrayList<>();

    private List<EntityType<?>> mobCandidates;

    Ball winningBall;
    int winningBallU;

    LidUIParticle lowerLid;
    LidUIParticle lowerInnerLid;
    LidUIParticle upperLid;

    float openingSequence;
    float textFade;
    private EntityType<?> selectedEntityType;
    private ItemStack selectedEgg = ItemStack.EMPTY;

    public MobWheel(int x, int y, ScavengerWorldCreateScreen screen) {
        super(x, y, WIDTH, HEIGHT, screen);
        initMobCandidates();
        this.initBalls();
    }

    public static boolean isRollableMob(EntityType<?> entityType) {
        boolean isMisc = entityType.getCategory() == MobCategory.MISC && !(
                entityType.equals(EntityTypes.COPPER_GOLEM)
                        || entityType.equals(EntityTypes.SNOW_GOLEM)
                        || entityType.equals(EntityTypes.IRON_GOLEM)
                        || entityType.equals(EntityTypes.VILLAGER)
        );

        if (isMisc || !DefaultAttributes.hasSupplier(entityType)) {
            return false;
        }

        return CONFIG.gameplay.isMobAllowed(EntityType.getKey(entityType));
    }

    private void initMobCandidates() {
        if (mobCandidates != null) {
            return;
        }

        List<EntityType<?>> candidates = new ArrayList<>();
        Set<Identifier> completedMobs = CONFIG.gameplay.removeMobAfterWin
                ? RunHistory.getCompletedTargets(ScavengerSavedData.GameType.MOB)
                : Set.of();

        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (isRollableMob(type) && !completedMobs.contains(EntityType.getKey(type))) {
                candidates.add(type);
            }
        }

        if (candidates.isEmpty()) {
            candidates.add(EntityTypes.PIG);
        }

        mobCandidates = List.copyOf(candidates);
    }

    private EntityType<?> randomMobType() {
        return mobCandidates.get(screen.random.nextInt(mobCandidates.size()));
    }

    public static ItemStack createSpawnEgg(EntityType<?> type) {
        if (type == null) {
            return ItemStack.EMPTY;
        }

        return SpawnEggItem.byId(type).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private void initBalls() {
        float maxX = INNER_WIDTH - Ball.SIZE;
        float maxY = INNER_HEIGHT - Ball.SIZE;
        float minimumDistance = Ball.SIZE * 0.8f;

        for (int i = 0; i < BALL_COUNT; i++) {
            float x = shakeRandom.nextFloat() * maxX;
            float y = shakeRandom.nextFloat() * maxY;

            for (int attempt = 0; attempt < 64 && this.overlapsExistingBall(balls, x, y, minimumDistance); attempt++) {
                x = shakeRandom.nextFloat() * maxX;
                y = shakeRandom.nextFloat() * maxY;
            }

            Ball ball = this.createRandomBall(x, y, this.randomMobType(), shakeRandom);
            ball.rotation = shakeRandom.nextFloat() * 360;
            ball.oRotation = rotation;
            balls.add(ball);
        }

        for (int i = 0; i < BALL_COUNT; i++) {
            float x = shakeRandom.nextFloat() * maxX;
            float y = shakeRandom.nextFloat() * maxY;

            for (int attempt = 0; attempt < 64 && this.overlapsExistingBall(shadowBalls, x, y, minimumDistance); attempt++) {
                x = shakeRandom.nextFloat() * maxX;
                y = shakeRandom.nextFloat() * maxY;
            }

            shadowBalls.add(new Ball(x, y, Ball.SHADOW, null, 0, 0, Ball.SIZE, Ball.SIZE));
        }
    }

    private boolean overlapsExistingBall(List<Ball> balls, float x, float y, float minimumDistance) {
        float radius = Ball.SIZE * 0.5f;
        float centerX = x + radius;
        float centerY = y + radius;
        float minimumDistanceSquared = minimumDistance * minimumDistance;

        for (Ball ball : balls) {
            Vector2f position = ball.getPosition();
            float dx = centerX - (position.x + radius);
            float dy = centerY - (position.y + radius);

            if (dx * dx + dy * dy < minimumDistanceSquared) {
                return true;
            }
        }

        return false;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(xOffset, yOffset);

        if (CONFIG.wheels.scaleMobWheel != 1f) {
            guiGraphics.pose().translate(this.getX()+this.width/2f, this.getY()+this.height/2f);
            guiGraphics.pose().scale(CONFIG.wheels.scaleMobWheel);
            guiGraphics.pose().translate(-this.getX()-this.width/2f, -this.getY()-this.height/2f);
        }

        float realPartialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);

        Vector2f vec2 = new Vector2f(0, 0);
        if (shakeAmplitude > 0.05) {
            vec2.set(shakeRandom.nextFloat(-shakeAmplitude, shakeAmplitude), shakeRandom.nextFloat(-shakeAmplitude, shakeAmplitude));
            vec2.normalize(shakeAmplitude);
            guiGraphics.pose().translate(vec2.x, vec2.y);
        }
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE, this.getX(), this.getY(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

        Font font = Minecraft.getInstance().font;
        Component mob = Component.translatable("scavenger.mob").withStyle(ChatFormatting.BOLD);
        Component finalComponent = mob.copy().withColor(0xff32c8ea).append(" ").append(mob.copy().withColor(0xffcafafc)).append(" ").append(mob.copy().withColor(0xff32c8ea));
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX()+this.getWidth()/2f, this.getY()+4);
        guiGraphics.pose().scale(1.25f);
        guiGraphics.text(font, finalComponent, -font.width(finalComponent)/2, 0, 0xffcafafc, false);
        guiGraphics.pose().popMatrix();

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX()+100,this.getY()+151);
        guiGraphics.pose().rotate(thingyRot);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE_THINGY, -12, -4, 0, 0, 24, 8, 24, 8);
        guiGraphics.pose().popMatrix();

        // BALLS
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX()+INNER_X, this.getY()+INNER_Y);
        guiGraphics.pose().translate(-vec2.x*0.5f, -vec2.y*0.5f);
        guiGraphics.enableScissor(0,0,INNER_WIDTH,INNER_HEIGHT);
        for (Ball ball : shadowBalls) {
            ball.extractRenderState(guiGraphics, mouseX, mouseY, realPartialTick);
        }
        for (Ball ball : balls) {
            ball.extractRenderState(guiGraphics, mouseX, mouseY, realPartialTick);
        }
        guiGraphics.disableScissor();

        if (winningBall != null) {
            guiGraphics.enableScissor(16-INNER_X, 122-INNER_Y, 50-INNER_X, 1000);
            winningBall.extractRenderState(guiGraphics, mouseX, mouseY, realPartialTick);
            guiGraphics.disableScissor();
        }
        guiGraphics.pose().popMatrix();
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE_TOP, this.getX(), this.getY(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

        guiGraphics.pose().popMatrix();
        renderReveal(guiGraphics);
    }

    @Override
    public void tick() {
        if (this.lowerLid != null) {
            lowerLid.tick();
            if (lowerLid.isExpired()) {
                lowerLid = null;
            }
        }
        if (this.lowerInnerLid != null) {
            lowerInnerLid.tick();
            if (lowerInnerLid.isExpired()) {
                lowerInnerLid = null;
            }
        }
        if (this.upperLid != null) {
            upperLid.tick();
            if (upperLid.isExpired()) {
                upperLid = null;
            }
        }

        if (hitSoundCooldown > 0) {
            hitSoundCooldown--;
        }

        balls.forEach(Ball::tick);
        balls.forEach(Ball::constrainToBounds);
        this.resolveBallCollisions(balls);
        balls.forEach(Ball::constrainToBounds);

        shadowBalls.forEach(Ball::tick);
        shadowBalls.forEach(Ball::constrainToBounds);
        this.resolveBallCollisions(shadowBalls);
        shadowBalls.forEach(Ball::constrainToBounds);

        balls.removeIf(Ball::isInvalid);
        shadowBalls.removeIf(Ball::isInvalid);

        if (winningBall != null) {
            winningBall.tick();
        }
    }

    private void resolveBallCollisions(List<Ball> balls) {
        float bounciness = this.getBounciness();

        for (int i = 0; i < balls.size(); i++) {
            Ball a = balls.get(i);
            if (!a.colliding) {
                continue;
            }

            for (int j = i + 1; j < balls.size(); j++) {
                Ball b = balls.get(j);
                if (!b.colliding) {
                    continue;
                }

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
        winningBall = null;
        balls.forEach(ball -> ball.velocity.add(shakeRandom.nextFloat()*5-2.5f, -2-shakeRandom.nextFloat()*4));
        shadowBalls.forEach(ball -> ball.velocity.add(shakeRandom.nextFloat()*5-2.5f, -2-shakeRandom.nextFloat()*4));
        tween.tweenMethod(this::setShakeAmplitude, 0f, 1f, 0.1);
        tween.parallel().tweenMethod(this::setThingyRot, 0f, 3.1415926f, 0.25f).setTransitionType(TransitionType.QUAD).setEaseType(EaseType.EASE_IN);
        tween.tweenInterval(0.25d);
        tween.tweenMethod(this::setThingyRot, 3.1415926f, 0f, 0.5f).setTransitionType(TransitionType.CUBIC).setEaseType(EaseType.EASE_IN);
        tween.tweenInterval(CONFIG.wheels.mobRollTime);
        tween.tweenMethod(this::setShakeAmplitude, 1f, 0f, 0.3);
        tween.tweenInterval(1d);
        tween.tweenRunnable(() -> Minecraft.getInstance().submit(this::finishSpin));
    }

    @Override
    protected void configureRevealTween(Tween tween) {
        tween.tweenMethod(f -> this.openingSequence = this.textFade = f, 0f, 0f, 0f);
        tween.tweenInterval(0.75d);
        tween.setTransitionType(TransitionType.CUBIC);
        tween.tweenMethod(this::setRevealProgress, 0f, 1f, 0.75d).setEaseType(EaseType.EASE_OUT);
        tween.parallel().tweenMethod(f -> this.openingSequence = f, 0f, 1f, 1).setTransitionType(TransitionType.LINEAR);
        tween.tweenRunnable(this::spawnLidParticles);
        tween.tweenInterval(0.2d);
        tween.tweenMethod(f -> this.textFade = f, 0f, 1f, 0.5d).setTransitionType(TransitionType.LINEAR);
    }

    private void spawnLidParticles() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VAULT_OPEN_SHUTTER, 1f));
        this.upperLid = new LidUIParticle(winningBallU, 1, 60, 0, 0, UIParticle.Layer.SCREEN, 0);
        this.lowerInnerLid = new LidUIParticle(winningBallU, 2, 60, 0, 0, UIParticle.Layer.SCREEN, 0);
        this.lowerLid = new LidUIParticle(winningBallU, 3, 60, 0, 0, UIParticle.Layer.SCREEN, 0);
    }

    @Override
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
        if (openingSequence < 1) {
            guiGraphics.pose().translate(
                    shakeRandom.nextFloat(-openingSequence, openingSequence),
                    shakeRandom.nextFloat(-openingSequence, openingSequence)
            );
            guiGraphics.pose().rotate(-revealProgress*3.1415926f*2);
            guiGraphics.pose().scale(revealProgress);
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, BIG_BALLS, -32, -32, winningBallU*64, 0, 64, 64, 256, 256);
        } else {
            guiGraphics.pose().scale(revealProgress);
            ShatterColor textColor = new ShatterColor(1f,1f,1f,textFade);
            int argb = textColor.getARGB();

            if (this.lowerInnerLid != null) {
                lowerInnerLid.render(guiGraphics, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
            }
            if (!CONFIG.misc.displayJustTheMobBall) {
                guiGraphics.pose().pushMatrix();
                guiGraphics.pose().scale(revealProgress * 2.5f);
                guiGraphics.item(stack, -8, -8);
                guiGraphics.pose().popMatrix();
            }
            if (this.lowerLid != null) {
                lowerLid.render(guiGraphics, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
            }
            if (this.upperLid != null) {
                upperLid.render(guiGraphics, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
            }
            if (!CONFIG.misc.displayJustTheMobBall) {
                guiGraphics.pose().scale(revealProgress * 2.5f);
                Component name = getCurrentEntryName();
                List<FormattedCharSequence> list = font.split(name, 192 / 2);
                guiGraphics.pose().scale(0.5f);
                int y = 20;
                for (FormattedCharSequence sequence : list) {
                    guiGraphics.text(font, sequence, -font.width(sequence) / 2, y, argb, true);
                    y += 10;
                }
                Component description = getCurrentEntryDescription();
                if (description != null && !description.getString().isEmpty()) {
                    guiGraphics.pose().scale(0.66f);
                    y = (int) (y * 1.5f) + 4;
                    for (FormattedCharSequence sequence : font.split(description, 192)) {
                        guiGraphics.text(font, sequence, -font.width(sequence) / 2, y, argb, true);
                        y += 9;
                    }
                }
            }
        }

        guiGraphics.pose().popMatrix();
    }

    @Override
    protected boolean shouldRevealEntry() {
        return !CONFIG.wheels.removeMobReveal;
    }

    @Override
    protected void finishSpin() {
        Ball ball = this.getClosestToExit(balls);

        if (ball == null) {
            ball = this.winningBall;
        }

        if (ball != null) {
            ball.colliding = false;
            ball.winning = true;
            this.selectedEntityType = ball.entityType;
            this.selectedEgg = createSpawnEgg(ball.entityType);
            this.winningBallU = ball.textureU;
        }
        if (!shouldRevealEntry()) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VAULT_OPEN_SHUTTER, 1f));
        }

        isDone = true;
        rolling = false;
        applySelection();

        if (shouldRevealEntry() && hasRevealEntry()) {
            revealEntry();
        }
    }

    @Override
    protected void clearSelection() {
        this.selectedEntityType = null;
        this.selectedEgg = ItemStack.EMPTY;
        this.screen.setChosenMob(null);
    }

    @Override
    protected void applySelection() {
        if (this.selectedEntityType != null) {
            this.screen.setChosenMob(EntityType.getKey(this.selectedEntityType));
        }
    }

    @Override
    protected ItemStack getCurrentEntryStack() {
        return this.selectedEgg;
    }

    @Override
    protected Component getCurrentEntryName() {
        return this.selectedEntityType == null ? Component.empty() : this.selectedEntityType.getDescription();
    }

    @Override
    public void setRotation(float rotation) {
        this.rotation = rotation;
    }

    private void setShakeAmplitude(float shakeAmplitude) {
        this.shakeAmplitude = shakeAmplitude;
    }

    public void setThingyRot(float thingyRot) {
        this.thingyRot = thingyRot;
    }

    private float getBounciness() {
        return Mth.lerp(Mth.clamp(this.shakeAmplitude, 0f, 1f), MIN_BOUNCINESS, MAX_BOUNCINESS);
    }

    private Ball getClosestToExit(List<Ball> balls) {
        return balls.stream().min(Comparator.comparing(ball -> ball.position.distanceSquared(0,INNER_HEIGHT))).orElse(null);
    }

    public class Ball {
        public static final Identifier ATLAS = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/balls.png");
        public static final Identifier SHADOW = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/ball_shadow.png");
        private static final int ATLAS_COLUMNS = 4;
        private static final int ATLAS_ROWS = 3;
        private static final int ATLAS_WIDTH = 124;
        private static final int ATLAS_HEIGHT = 93;
        private static final float GRAVITY = 0.34f;
        private static final float DRAG = 0.99f;
        private static final float MAX_SPEED = 12f;
        private static final float SHAKE_JITTER = 0.18f;
        private static final float SHAKE_SPIN = 4f;
        private static final float SWIRL_ACCELERATION = 0.3f;
        private static final float SWIRL_SPIN = 1.5f;

        public static final int SIZE = 31;

        private float oX;
        private float oY;
        private float oRotation;

        private final Vector2f position = new Vector2f();
        private final Vector2f velocity = new Vector2f();
        private float rotation;
        private float angularVelocity;
        private final Vector2i dimensions = new Vector2i(SIZE, SIZE);

        private final Identifier ballTexture;
        private final int textureU;
        private final int textureV;
        private final int textureWidth;
        private final int textureHeight;

        public final EntityType<?> entityType;

        private boolean winning;
        public boolean colliding = true;
        private boolean valid = true;
        private int hitCooldown;

        public Ball(float x, float y, Identifier ballTexture, EntityType<?> entityType, int textureU, int textureV, int textureWidth, int textureHeight) {
            this.ballTexture = ballTexture;
            this.entityType = entityType;
            this.textureU = textureU;
            this.textureV = textureV;
            this.textureWidth = textureWidth;
            this.textureHeight = textureHeight;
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
            return 12;
        }

        public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(Mth.lerp(partialTick, oX, position.x), Mth.lerp(partialTick, oY, position.y));
            guiGraphics.pose().translate(dimensions.x/2, dimensions.y/2);
            guiGraphics.pose().rotate(Mth.lerp(partialTick, oRotation, rotation) * Mth.DEG_TO_RAD);
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ballTexture, -dimensions.x/2, -dimensions.y/2, textureU*SIZE, textureV*SIZE, dimensions.x, dimensions.y, textureWidth, textureHeight);
            guiGraphics.pose().popMatrix();
        }

        public void tick() {
            if (this.hitCooldown > 0) {
                this.hitCooldown--;
            }

            if (this.isOutOfBounds() && this.valid) {
                this.invalidate();
            }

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
            if (shakeAmplitude <= 0.05f) {
                this.angularVelocity *= 0.92f;

                if (Math.abs(this.angularVelocity) < 0.05f) {
                    this.angularVelocity = 0f;
                }

                this.rotation += this.angularVelocity;
                return;
            }

            float travelledX = this.position.x - this.oX;
            float rollSpin = (travelledX / this.getRadius()) * Mth.RAD_TO_DEG;
            this.angularVelocity = Mth.lerp(0.35f, this.angularVelocity, rollSpin);

            this.angularVelocity += (shakeRandom.nextFloat() * 2f - 1f) * SHAKE_SPIN * shakeAmplitude;
            this.angularVelocity -= SWIRL_SPIN * shakeAmplitude;

            this.rotation += this.angularVelocity;
        }

        private void playHitSound(float impactSpeed) {
            if (this.entityType == null || !this.valid || impactSpeed < MIN_HIT_SPEED) {
                return;
            }

            if (this.hitCooldown > 0 || MobWheel.this.hitSoundCooldown > 0) {
                return;
            }

            float strength = Mth.clamp(impactSpeed / 12f, 0f, 1f);
            float volume = Mth.lerp(strength, 0.05f, 0.6f);
            float pitch = Mth.lerp(strength, 0.75f, 1.15f) * (0.97f + shakeRandom.nextFloat() * 0.06f);

            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(BALL_HIT, pitch, volume));
            this.hitCooldown = BALL_HIT_COOLDOWN_TICKS;
            MobWheel.this.hitSoundCooldown = WHEEL_HIT_COOLDOWN_TICKS;
        }

        public void constrainToBounds() {
            float bounciness = MobWheel.this.getBounciness();
            float maxX = INNER_WIDTH - dimensions.x;
            float maxY = INNER_HEIGHT - dimensions.y;

            if (position.x < 0f) {
                position.x = 0f;
                if (velocity.x < 0f) {
                    float impactSpeed = -velocity.x;
                    velocity.x = impactSpeed * bounciness;
                    this.playHitSound(impactSpeed);
                }
            } else if (position.x > maxX) {
                position.x = maxX;
                if (velocity.x > 0f) {
                    float impactSpeed = velocity.x;
                    velocity.x = -impactSpeed * bounciness;
                    this.playHitSound(impactSpeed);
                }
            }

            if (position.y < 0f) {
                position.y = 0f;
                if (velocity.y < 0f) {
                    float impactSpeed = -velocity.y;
                    velocity.y = impactSpeed * bounciness;
                    this.playHitSound(impactSpeed);
                }
            } else if (position.y > maxY) {
                if (!colliding) {
                    return;
                }
                position.y = maxY;
                if (velocity.y > 0f) {
                    float impactSpeed = velocity.y;
                    velocity.y = -impactSpeed * bounciness;
                    this.playHitSound(impactSpeed);
                }
                // A little floor friction helps the balls settle when they are not being shaken.
                velocity.x *= 0.92f;
            }
        }

        public boolean isOutOfBounds() {
            int halfX = dimensions.x/2;
            int halfY = dimensions.y/2;
            return position.x < -halfX || position.x > INNER_WIDTH + halfX
                    || position.y < -halfY || position.y > INNER_HEIGHT + halfY;
        }

        public void invalidate() {
            if (this.winning) {
                this.position.set(33-INNER_X-dimensions.x/2, 121-INNER_Y-dimensions.y/2);
                this.velocity.set(0, 0);
                this.updateOldPos();
            }
            this.valid = false;

            if (this.entityType != null) {
                winningBall = this;
            }
        }

        public boolean isInvalid() {
            return !valid;
        }
    }

    private Ball createRandomBall(float x, float y, EntityType<?> entityType, Random random) {
        int sprite = random.nextInt(Ball.ATLAS_COLUMNS * Ball.ATLAS_ROWS);
        int u = (sprite % Ball.ATLAS_COLUMNS);
        int v = (sprite / Ball.ATLAS_COLUMNS);
        return new Ball(x, y, Ball.ATLAS, entityType, u, v, Ball.ATLAS_WIDTH, Ball.ATLAS_HEIGHT);
    }
}
