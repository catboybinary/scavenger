package meow.binary.scavenger.data;

import net.minecraft.advancements.AdvancementType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record AdvancementEntry(Identifier id, AdvancementType type, Component name, Component description, ItemStack icon) {
}
