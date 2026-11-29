package meow.binary.scavenger.client;

import meow.binary.scavenger.data.ScavengerSavedData;
import meow.binary.scavenger.data.modifier.ScavengerModifier;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class ClientScavengerData {
    public static ScavengerSavedData.GameType gameType = ScavengerSavedData.GameType.ITEM;
    public static Item item = Items.AIR;
    public static Identifier mob = Identifier.parse("minecraft:pig");
    public static Identifier advancement = Identifier.parse("minecraft:story/root");
    public static Identifier modifier = Modifiers.NONE.getId();
    public static long winTimestamp = 0L;
    public static long worldSeed = 0L;

    public static void setTarget(ScavengerSavedData.GameType type, Identifier targetId) {
        gameType = type;

        switch (type) {
            case ITEM -> item = BuiltInRegistries.ITEM.getValue(targetId);
            case MOB -> mob = targetId;
            case ADVANCEMENT -> advancement = targetId;
        }
    }

    public static Identifier getTargetId() {
        return switch (gameType) {
            case ITEM -> BuiltInRegistries.ITEM.getKey(item);
            case MOB -> mob;
            case ADVANCEMENT -> advancement;
        };
    }

    public static void clear() {
        gameType = ScavengerSavedData.GameType.ITEM;
        item = Items.AIR;
        mob = Identifier.parse("minecraft:pig");
        advancement = Identifier.parse("minecraft:story/root");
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
}
