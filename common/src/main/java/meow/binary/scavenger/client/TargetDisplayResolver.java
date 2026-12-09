package meow.binary.scavenger.client;

import meow.binary.scavenger.Scavenger;
import meow.binary.scavenger.data.AdvancementEntry;
import meow.binary.scavenger.data.ScavengerSavedData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import java.util.Optional;

public final class TargetDisplayResolver {
    private TargetDisplayResolver() {
    }

    public record TargetDisplay(ItemStack icon, Component name, Component label) {
    }

    public static TargetDisplay resolve(ScavengerSavedData.GameType gameType, Identifier targetId, Identifier modifierId,
                                        AdvancementEntry advancement) {
        return switch (gameType) {
            case ITEM -> {
                Optional<Item> item = BuiltInRegistries.ITEM.getOptional(targetId);
                int count = modifierId == null ? 1 : Scavenger.getItemCount(modifierId);
                ItemStack icon = item.map(found -> new ItemStack(found, count)).orElse(ItemStack.EMPTY);
                yield new TargetDisplay(icon, resolveName(gameType, targetId, advancement), label(gameType));
            }
            case MOB -> {
                Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(targetId);
                ItemStack icon = type.flatMap(SpawnEggItem::byId).map(ItemStack::new).orElse(ItemStack.EMPTY);
                yield new TargetDisplay(icon, resolveName(gameType, targetId, advancement), label(gameType));
            }
            case ADVANCEMENT -> {
                if (advancement == null) {
                    yield new TargetDisplay(ItemStack.EMPTY, Component.literal(String.valueOf(targetId)), label(gameType));
                }
                yield new TargetDisplay(advancement.icon(), advancement.name().copy(), label(gameType));
            }
        };
    }

    /**
     * Resolves only the display name, without building any item stacks. Used where item components
     * may not be bound yet (such as the world selection screen).
     */
    public static Component resolveName(ScavengerSavedData.GameType gameType, Identifier targetId,
                                        AdvancementEntry advancement) {
        return switch (gameType) {
            case ITEM -> {
                Optional<Item> item = BuiltInRegistries.ITEM.getOptional(targetId);
                if (item.isEmpty()) {
                    yield Component.literal(String.valueOf(targetId));
                }
                try {
                    yield new ItemStack(item.get()).getHoverName().copy();
                } catch (NullPointerException exception) {
                    // Components are not bound yet; fall back to the raw id.
                    yield Component.literal(targetId.toString());
                }
            }
            case MOB -> {
                Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(targetId);
                yield type.map(entityType -> entityType.getDescription().copy()).orElseGet(() -> Component.literal(String.valueOf(targetId)));
            }
            case ADVANCEMENT -> advancement == null
                    ? Component.literal(String.valueOf(targetId))
                    : advancement.name().copy();
        };
    }

    public static Component label(ScavengerSavedData.GameType gameType) {
        return switch (gameType) {
            case ITEM -> Component.translatable("scavenger.victory.item_label");
            case MOB -> Component.translatable("scavenger.victory.mob_label");
            case ADVANCEMENT -> Component.translatable("scavenger.victory.advancement_label");
        };
    }
}
