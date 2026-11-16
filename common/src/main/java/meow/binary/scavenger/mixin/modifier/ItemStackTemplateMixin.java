package meow.binary.scavenger.mixin.modifier;

import meow.binary.scavenger.data.modifier.ModifierState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStackTemplate.class)
public abstract class ItemStackTemplateMixin {
    /**
     * Recipe results are built from templates and normally rejected when their count is
     * above the stack's max size. With Singularity that would turn every multi-output
     * recipe (e.g. 4 planks) into air, so allow the result here and let ResultSlot split
     * it into individual stacks when it is taken.
     */
    @Inject(method = "validate", at = @At("HEAD"), cancellable = true)
    private void scavenger$allowOverstackedResult(ItemStack result, CallbackInfoReturnable<ItemStack> cir) {
        if (ModifierState.isSingularityActive() && result.getCount() > 1) {
            cir.setReturnValue(result);
        }
    }
}
