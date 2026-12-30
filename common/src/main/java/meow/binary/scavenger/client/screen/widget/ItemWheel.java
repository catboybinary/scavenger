package meow.binary.scavenger.client.screen.widget;

import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import it.hurts.shatterbyte.shatterlib.client.animation.Tween;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.EaseType;
import it.hurts.shatterbyte.shatterlib.client.animation.easing.TransitionType;
import it.hurts.shatterbyte.shatterlib.client.particle.UIParticle;
import it.hurts.shatterbyte.shatterlib.util.AnimationUtils;
import it.hurts.shatterbyte.shatterlib.util.ShatterColor;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.RunHistory;
import meow.binary.scavenger.client.particle.StarUIParticle;
import meow.binary.scavenger.client.screen.ScavengerWorldCreateScreen;
import meow.binary.scavenger.data.ScavengerSavedData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector2f;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static meow.binary.scavenger.Scavenger.CONFIG;

public class ItemWheel extends AbstractWheel {
    public static final Identifier WHEEL_METAL = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/wheel_metal.png");
    public static final Identifier WHEEL_WOOD = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/wheel_wood.png");
    public static final Identifier WHEEL_TR_LEFT = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/wheel_tr_left.png");
    public static final Identifier WHEEL_TR_RIGHT = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/wheel_tr_right.png");
    public static final Identifier ARROW = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "textures/gui/arrow.png");
    public static final double QUARTER_PI = Math.PI / 4d;

    public static final RenderPipeline MULTIPLIED_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ONE)))
            .withLocation(Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "multiply"))
            .build();

    boolean shouldPlaySound;
    private int lastSegment = -1;

    NonNullList<Item> items = NonNullList.withSize(8, Items.BARRIER);

    public ItemWheel(int x, int y, int width, int height, ScavengerWorldCreateScreen screen) {
        super(x, y, width, height, screen);
        Set<Item> configuredItems;
        if (Scavenger.CONFIG.gameplay.rollableItems == null) {
            configuredItems = Set.of();
        } else {
            configuredItems = new HashSet<>(Scavenger.CONFIG.gameplay.rollableItems);
            configuredItems.removeIf(i -> i == null || i == Items.AIR);
        }

        Set<Identifier> completedItems = CONFIG.gameplay.removeItemAfterWin
                ? RunHistory.getCompletedTargets(ScavengerSavedData.GameType.ITEM)
                : Set.of();

        List<Item> allItems = BuiltInRegistries.ITEM.stream()
                .filter(item -> item != Items.AIR)
                .filter(item -> !isDefaultExcludedItem(item))
                .filter(item -> {
                    if (configuredItems.isEmpty()) {
                        return true;
                    }

                    boolean isConfigured = configuredItems.contains(item);
                    return Scavenger.CONFIG.gameplay.rollableItemsIsBlacklist != isConfigured;
                })
                .filter(item -> !completedItems.contains(BuiltInRegistries.ITEM.getKey(item)))
                .collect(Collectors.toList());

        if (allItems.isEmpty()) {
            allItems = BuiltInRegistries.ITEM.stream()
                    .filter(item -> item != Items.AIR)
                    .filter(item -> !isDefaultExcludedItem(item))
                    .filter(item -> !completedItems.contains(BuiltInRegistries.ITEM.getKey(item)))
                    .collect(Collectors.toList());
        }

        Collections.shuffle(allItems, screen.random);

        for (int i = 0; !allItems.isEmpty() && i < items.size(); i++) {
            items.set(i, allItems.get(i % allItems.size()));
        }
    }

    private static boolean isDefaultExcludedItem(Item item) {
        return item.getDefaultInstance().is(Scavenger.UNROLLABLE_BY_DEFAULT);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        //RenderUtils.renderOutline(guiGraphics, this.getX(), this.getY(), this.width, this.height, 0xffff0000);
        int currentSegment = lastSegment;
        int woodColor = AnimationUtils.COLOR.lerp(new ShatterColor(0xffffffff), new ShatterColor(0xff999999), darken).getARGB();
        int selectionColor = AnimationUtils.COLOR.lerp(new ShatterColor(0xff000000), new ShatterColor(0xffbbbbbb), darken).getARGB();
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(xOffset, yOffset);

        if (Scavenger.CONFIG.wheels.scaleItemWheel != 1f) {
            guiGraphics.pose().translate(this.getX()+this.width/2f, this.getY()+this.height/2f);
            guiGraphics.pose().scale(Scavenger.CONFIG.wheels.scaleItemWheel);
            guiGraphics.pose().translate(-this.getX()-this.width/2f, -this.getY()-this.height/2f);
        }

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX() + this.width / 2f, this.getY() + this.height / 2f);
        guiGraphics.pose().rotate(rotation);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WHEEL_WOOD, -105, -105, 0, 0, 210, 210, 210, 210, woodColor);
        if (isDone) {
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().rotate(-Mth.HALF_PI * ((currentSegment + 1) / 2));
            guiGraphics.blit(MULTIPLIED_PIPELINE, currentSegment % 2 == 0 ? WHEEL_TR_LEFT : WHEEL_TR_RIGHT, -105, -105, 0, 0, 210, 210, 210, 210, selectionColor);
            guiGraphics.pose().popMatrix();
        }

        guiGraphics.pose().rotate((float) (QUARTER_PI / 2f));
        for (Item item : items.reversed()) {
            guiGraphics.item(item.getDefaultInstance(), -8, -68);
            guiGraphics.pose().rotate((float) QUARTER_PI);
        }
        guiGraphics.pose().popMatrix();
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WHEEL_METAL, this.getX(), this.getY(), 0, 0, 210, 210, 210, 210);

        float arrowTilt = (float) (Math.max(0.65f, rotation % (QUARTER_PI)) - 0.65f) * 1.5f;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(this.getX() + this.width / 2f, this.getY() + 13);
        guiGraphics.pose().rotate(-arrowTilt);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ARROW, -15, -14, 0, 0, 30, 28, 30, 28);
        guiGraphics.pose().popMatrix();

//        guiGraphics.drawString(Minecraft.getInstance().font, String.valueOf(lastSegment), this.getX(), this.getY() + 18, 0xffffffff);
//        guiGraphics.renderItem(this.getCurrentItem().getDefaultInstance(), this.getX(), this.getY());

        if (shouldPlaySound) {
            shouldPlaySound = false;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 2f));
        }


        guiGraphics.pose().popMatrix();
        renderReveal(guiGraphics);
    }

    @Override
    protected boolean shouldRevealEntry() {
        return !CONFIG.wheels.removeItemReveal;
    }

    @Override
    protected void configureSpinTween(Tween tween) {
        tween.setTransitionType(TransitionType.QUART);
        tween.setEase(EaseType.EASE_OUT);
        tween.tweenMethod(this::setRotation, rotation, rotation + screen.random.nextFloat((float) (Math.PI * 8), (float) (Math.PI * 10)), Scavenger.CONFIG.wheels.itemRollTime);
        tween.tweenRunnable(() -> Minecraft.getInstance().submit(this::finishSpin));
        tween.tweenMethod(this::setDarken, 0f, 1f, 0.4d).setEaseType(EaseType.EASE_IN_OUT).setTransitionType(TransitionType.SINE);
    }

    @Override
    protected void clearSelection() {
        screen.setChosenItem(Items.AIR);
    }

    @Override
    protected void applySelection() {
        screen.setChosenItem(getCurrentItem());
    }

    @Override
    protected ItemStack getCurrentEntryStack() {
        return getCurrentItem().getDefaultInstance();
    }

    @Override
    protected Component getCurrentEntryName() {
        return getCurrentEntryStack().getStyledHoverName();
    }

    @Override
    public void setRotation(float value) {
        float fullRotation = (float) (value % (Math.PI * 2d));
        if (fullRotation < 0) fullRotation += (float)(Math.PI * 2d);

        this.rotation = fullRotation;

        int currentSegment = (int)(fullRotation / QUARTER_PI);

        if (currentSegment != lastSegment) {
            lastSegment = currentSegment;
            shouldPlaySound = true;
            spawnArrowSparkles();
        }
    }

    private void spawnArrowSparkles() {
        float scale = Scavenger.CONFIG.wheels.scaleItemWheel;
        float pivotX = this.getX() + this.width / 2f;
        float pivotY = this.getY() + this.height / 2f;
        float tipX = this.getX() + this.width / 2f;
        float tipY = this.getY() + 26f;

        if (scale != 1f) {
            tipX = pivotX + (tipX - pivotX) * scale;
            tipY = pivotY + (tipY - pivotY) * scale;
        }

        tipX += xOffset;
        tipY += yOffset;

        for (int i = 0; i < 3; i++) {
            StarUIParticle particle = new StarUIParticle(
                    sparkleRandom.nextFloat(0.75f, 1.75f),
                    sparkleRandom.nextInt(10, 16),
                    tipX + sparkleRandom.nextFloat(-5f, 5f),
                    tipY + sparkleRandom.nextFloat(-2f, 4f),
                    UIParticle.Layer.SCREEN,
                    2
            );

            ShatterColor color = new ShatterColor(0xfff8e7b5);
            particle.setRenderPipeline(UIParticle.ADDITIVE_PIPELINE);
            particle.getTransform().setSize(new Vector2f(1, 1).mul(sparkleRandom.nextFloat(0.65f, 1.15f)));
            particle.getTransform().setRoll(sparkleRandom.nextFloat(-10f, 10f));
            particle.setGravity(0.33f);
            particle.setFriction(sparkleRandom.nextFloat(0.004f, 0.014f));
            particle.setRollVelocity(sparkleRandom.nextFloat(-0.45f, 0.45f));
            particle.setDirection(sparkleRandom.nextFloat(-1f, 1f), sparkleRandom.nextFloat(-1f, 1f));
            particle.setColors(color, color);
            particle.setScreen(this.screen);
            particle.getTransform().updateOldValues();
            particle.instantiate();
        }
    }

    private Item getCurrentItem() {
        if (lastSegment >= 0 && lastSegment < items.size()) {
            return items.get(lastSegment);
        }

        return Items.AIR;
    }
}
