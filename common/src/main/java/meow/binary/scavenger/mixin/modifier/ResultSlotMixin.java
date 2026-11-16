package meow.binary.scavenger.mixin.modifier;

import meow.binary.scavenger.data.modifier.ModifierState;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
    @Inject(method = "onTake", at = @At("TAIL"))
    private void scavenger$disperseOverstackedResult(Player player, ItemStack carried, CallbackInfo ci) {
        if (!ModifierState.isSingularityActive() || carried.getCount() <= 1) {
            return;
        }

        ResultSlot self = (ResultSlot) (Object) this;
        Inventory inventory = player.getInventory();
        int count = carried.getCount();
        ItemStack single = carried.copyWithCount(1);

        // Remove the overstacked result from wherever the click put it.
        if (self.getItem() == carried) {
            // Shift-click leaves the remainder in the result slot.
            self.set(ItemStack.EMPTY);
        } else if (player.containerMenu != null && player.containerMenu.getCarried() == carried) {
            // Normal click puts the result on the cursor.
            player.containerMenu.setCarried(ItemStack.EMPTY);
        } else {
            // Swap-click puts the result directly into an inventory slot.
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                if (inventory.getItem(i) == carried) {
                    inventory.setItem(i, ItemStack.EMPTY);
                    break;
                }
            }
        }

        carried.setCount(0);

        // Give the result back as individual stacks so it disperses across slots.
        for (int i = 0; i < count; i++) {
            ItemStack item = single.copy();
            if (!inventory.add(item)) {
                player.drop(item, false, Prediction.PREDICTED);
            }
        }
    }
}
