package meow.binary.scavenger.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import it.hurts.shatterbyte.shatterlib.ShatterLib;
import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.ClientScavengerData;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    private static final Identifier SCAVENGER_NOIR_POST_EFFECT = Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "noir");

    @Shadow
    @Final
    private RenderTarget mainRenderTarget;

    @Shadow
    @Final
    private CrossFrameResourcePool resourcePool;

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/resource/CrossFrameResourcePool;endFrame()V",
                    shift = At.Shift.BEFORE
            )
    )
    private void scavenger$applyNoirToScreen(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !ClientScavengerData.is(Modifiers.NOIR)) {
            return;
        }

        PostChain postChain = minecraft.getShaderManager().getPostChain(SCAVENGER_NOIR_POST_EFFECT, LevelTargetBundle.MAIN_TARGETS);
        if (postChain == null) {
            return;
        }

        try {
            postChain.process(this.mainRenderTarget, this.resourcePool);
        } catch (RuntimeException exception) {
            ShatterLib.LOGGER.warn("Failed to apply noir post effect", exception);
        }
    }
}
