package meow.binary.scavenger.client;

import meow.binary.scavenger.data.AdvancementEntry;
import meow.binary.scavenger.data.ScavengerSavedData;
import meow.binary.scavenger.data.modifier.ScavengerModifier;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ClientScavengerData {
    public static ScavengerSavedData.GameType gameType = ScavengerSavedData.GameType.ITEM;
    public static Item item = Items.AIR;
    public static Identifier mob = Identifier.parse("minecraft:pig");
    public static AdvancementEntry advancement = defaultAdvancement();
    public static Identifier modifier = Modifiers.NONE.getId();
    public static long winTimestamp = 0L;
    public static long worldSeed = 0L;
    public static int advancementTotal = 0;

    public static void setTarget(ScavengerSavedData.GameType type, Identifier targetId, AdvancementEntry advancementEntry) {
        gameType = type;

        switch (type) {
            case ITEM -> item = BuiltInRegistries.ITEM.getValue(targetId);
            case MOB -> mob = targetId;
            case ADVANCEMENT -> advancement = advancementEntry == null ? defaultAdvancement(targetId) : advancementEntry;
        }
    }

    public static Identifier getTargetId() {
        return switch (gameType) {
            case ITEM -> BuiltInRegistries.ITEM.getKey(item);
            case MOB -> mob;
            case ADVANCEMENT -> advancement.id();
        };
    }

    public static void clear() {
        gameType = ScavengerSavedData.GameType.ITEM;
        item = Items.AIR;
        mob = Identifier.parse("minecraft:pig");
        advancement = defaultAdvancement();
        modifier = Modifiers.NONE.getId();
        winTimestamp = 0L;
    }

    public static boolean isEmpty() {
        return modifier.equals(Modifiers.NONE.getId())
                && gameType == ScavengerSavedData.GameType.ITEM
                && item.equals(Items.AIR);
    }

    public static boolean is(ScavengerModifier otherModifier) {
        return modifier.equals(otherModifier.getId());
    }

    private static AdvancementEntry defaultAdvancement() {
        return defaultAdvancement(Identifier.parse("minecraft:story/root"));
    }

    private static AdvancementEntry defaultAdvancement(Identifier id) {
        return new AdvancementEntry(id, AdvancementType.TASK, Component.empty(), Component.empty(), ItemStack.EMPTY);
    }
}
