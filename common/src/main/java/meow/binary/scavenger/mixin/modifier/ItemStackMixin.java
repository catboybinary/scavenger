package meow.binary.scavenger.mixin.modifier;

import meow.binary.scavenger.data.modifier.ModifierState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemStack.class)
public class ItemStackMixin {
    public int getMaxStackSize() {
        ItemStack stack = (ItemStack) (Object) this;
        int maxStackSize = stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);

        // The max stack size component is per-item/per-stack, so it cannot be
        // changed globally for a single world. Cap its value instead.
        return ModifierState.isSingularityActive() ? Math.min(maxStackSize, 1) : maxStackSize;
    }
}
