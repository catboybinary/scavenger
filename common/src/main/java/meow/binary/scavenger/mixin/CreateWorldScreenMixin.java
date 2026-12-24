package meow.binary.scavenger.mixin;

import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.client.screen.ScavengerWorldCreateScreen;
import meow.binary.scavenger.data.AdvancementEntry;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {
    @Shadow
    public abstract void onClose();

    @Shadow
    public abstract WorldCreationUiState getUiState();

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void openPendingRestart(CallbackInfo ci) {
        if (Scavenger.CACHED_ADVANCEMENTS.isEmpty()) {
            WorldCreationContext settings = getUiState().getSettings();

            settings.dataPackResources().getAdvancements().getAllAdvancements().forEach(advancementHolder -> {
                DisplayInfo display = advancementHolder.value().display().orElse(null);
                if (display == null) {
                    return;
                }

                Scavenger.CACHED_ADVANCEMENTS.put(advancementHolder.id(), new AdvancementEntry(
                        advancementHolder.id(),
                        display.type(),
                        display.title(),
                        display.description(),
                        display.icon().create()
                ));
            });
        }

        if (ScavengerWorldCreateScreen.pendingRunHistory) {
           ScavengerWorldCreateScreen.pendingRunHistory = false;
           this.onClose();
           return;
        }

        if (!ScavengerWorldCreateScreen.hasPendingRestart()) {
           return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        CreateWorldScreen createWorldScreen = (CreateWorldScreen) (Object) this;

        ScavengerWorldCreateScreen.PendingRestart restart = ScavengerWorldCreateScreen.consumePendingRestart();
        createWorldScreen.getUiState().setGameMode(restart.hardcore()
               ? WorldCreationUiState.SelectedGameMode.HARDCORE
               : WorldCreationUiState.SelectedGameMode.SURVIVAL);
        minecraft.gui.setScreen(new ScavengerWorldCreateScreen(createWorldScreen, minecraft, restart.gameType(), restart.targetId(), restart.modifier(), restart.worldName(), true));
        ci.cancel();
    }

    @Inject(method = "onCreate", at = @At("HEAD"), cancellable = true)
    private void openScavengerWorldCreateScreen(CallbackInfo ci) {
        if (ScavengerWorldCreateScreen.isCreatingVanillaWorld()) {
           return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        CreateWorldScreen createWorldScreen = (CreateWorldScreen) (Object) this;
        minecraft.gui.setScreen(new ScavengerWorldCreateScreen(createWorldScreen, minecraft));
        ci.cancel();
    }
}
