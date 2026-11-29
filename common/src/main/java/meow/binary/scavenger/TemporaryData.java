package meow.binary.scavenger;

import meow.binary.scavenger.data.ScavengerSavedData;
import meow.binary.scavenger.registry.Modifiers;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class TemporaryData {
    public ScavengerSavedData.GameType gameType = ScavengerSavedData.GameType.ITEM;
    public Item item = Items.AIR;
    public Identifier mob = Identifier.parse("minecraft:pig");
    public Identifier advancement = Identifier.parse("minecraft:story/root");
    public Identifier modifier = Modifiers.NONE.getId();

    public void reset() {
        this.gameType = ScavengerSavedData.GameType.ITEM;
        this.item = Items.AIR;
        this.mob = Identifier.parse("minecraft:pig");
        this.advancement = Identifier.parse("minecraft:story/root");
        this.modifier = Modifiers.NONE.getId();
    }
}
