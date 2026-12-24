package meow.binary.scavenger.mixin;

import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(Screen.class)
public class ScreenMixin {
    @Inject(method = "getTooltipFromItem", at = @At("HEAD"), cancellable = true)
    private static void disableAdvancedTooltip(Minecraft minecraft, ItemStack itemStack, CallbackInfoReturnable<List<Component>> cir) {
        Level level = minecraft.level;

        if (level == null) {
            return;
        }

        if (Modifiers.isActive(Modifiers.TOURIST, level)) {
            cir.setReturnValue(itemStack.getTooltipLines(Item.TooltipContext.of(minecraft.level), minecraft.player, TooltipFlag.Default.NORMAL));
            cir.cancel();
        }
    }
}
