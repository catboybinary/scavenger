package meow.binary.scavenger.client;

import it.hurts.shatterbyte.shatterlib.module.config.ShatterConfig;
import it.hurts.shatterbyte.shatterlib.module.config.type.annotation.Comment;
import it.hurts.shatterbyte.shatterlib.module.config.type.annotation.Range;
import it.hurts.shatterbyte.shatterlib.util.ShatterColor;
import meow.binary.scavenger.Scavenger;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

public class Config extends ShatterConfig {
    public TimerCategory timer = new TimerCategory();
    public WheelsCategory wheels = new WheelsCategory();
    public GameplayCategory gameplay = new GameplayCategory();
    public ModifiersCategory modifiers = new ModifiersCategory();
    public MiscCategory misc = new MiscCategory();

    public int getVictoryAccentColorArgb() {
        return timer.colorFinished.getARGB();
    }

    public int getTimerDefaultColorArgb() {
        return timer.colorDefault.getARGB();
    }

    private static int parseHexColor(String value, int fallback) {
        if (value == null) {
            return fallback;
        }

        String normalized = value.trim();
        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1);
        }

        if (normalized.length() == 6) {
            normalized = "FF" + normalized;
        }

        if (normalized.length() != 8) {
            return fallback;
        }

        try {
            return Integer.parseUnsignedInt(normalized, 16);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    @Override
    public String getName() {
        return "scavenger";
    }

    @Override
    public int getSchemaVersion() {
        return 0;
    }

    public static class TimerCategory {
        @Range(min = 0f, max = 1f, step = 0.05f)
        public float backgroundOpacity = 0.6f;

        @Comment("Anchor point for the timer. Possible values: TOP_LEFT," +
                " TOP_CENTER," +
                " TOP_RIGHT," +
                " CENTER_LEFT," +
                " CENTER," +
                " CENTER_RIGHT," +
                " BOTTOM_LEFT," +
                " BOTTOM_CENTER," +
                " BOTTOM_RIGHT")
        public AnchorPoint anchorPoint = AnchorPoint.TOP_CENTER;
        public int xOffset = 0;
        public int yOffset = 0;
        @Comment("Moves the timer out of the way whenever toasts are on screen. (Only works if the anchor point is TOP_RIGHT)")
        public boolean moveTimerUnderToasts = true;
        public boolean showMs = true;
        public boolean moveItemLeft = false;
        public int sidePadding = 4;
        @Comment("Color used for the victory accent and winning timer text. Format: #AARRGGBB")
        public ShatterColor colorFinished = new ShatterColor(0xFF11D0F0);
        @Comment("Color used for the regular HUD timer text. Format: #AARRGGBB")
        public ShatterColor colorDefault = new ShatterColor(0xFF16F464);
        public boolean outlineColorMatch = false;
        public boolean showModifierText = true;
        public boolean showItemName = true;
        @Comment("Text alignment for the modifier and item name below the timer. INHERIT (follows anchor point), LEFT, CENTER, or RIGHT")
        public TextAlignment textAlignment = TextAlignment.INHERIT;
    }

    public static class WheelsCategory {
        public float itemRollTime = 4.5f;
        public float advancementRollTime = 4.5f;
        public float mobRollTime = 2.75f;
        public float modifierRollTime = 1.45f;
        @Range(min = 0.25f, max = 2f, step = 0.05f)
        public float scaleItemWheel = 1f;
        @Range(min = 0.25f, max = 2f, step = 0.05f)
        public float scaleAdvancementWheel = 1f;
        @Range(min = 0.25f, max = 2f, step = 0.05f)
        public float scaleMobWheel = 1f;
        @Range(min = 0.25f, max = 2f, step = 0.05f)
        public float scaleModifierWheel = 1f;
        @Comment("Removes the item reveal animation at the item wheel screen")
        public boolean removeItemReveal = false;
        @Comment("Removes the advancement reveal animation at the advancement wheel screen")
        public boolean removeAdvancementReveal = false;
        @Comment("Removes the mob reveal animation at the mob wheel screen")
        public boolean removeMobReveal = false;
        @Comment("Allows spinning the item and modifier wheels by clicking anywhere on the screen instead of only the wheel widget")
        public boolean clickAnywhereToSpin = false;
    }

    public static class GameplayCategory {
        @Comment("Item ids used to limit random item rolls")
        public ArrayList<Item> rollableItems = new ArrayList<>();

        @Comment("If true, rollableItems is a blacklist. If false, rollableItems is a whitelist")
        public boolean rollableItemsIsBlacklist = true;

        @Comment("Advancement ids used to limit random advancement rolls")
        public ArrayList<Identifier> rollableAdvancements = new ArrayList<>(List.of(
                Identifier.parse("minecraft:story/root"),
                Identifier.parse("minecraft:nether/root"),
                Identifier.parse("minecraft:end/root"),
                Identifier.parse("minecraft:adventure/root"),
                Identifier.parse("minecraft:husbandry/root")
        ));

        @Comment("If true, rollableAdvancements is a blacklist. If false, rollableAdvancements is a whitelist")
        public boolean rollableAdvancementsIsBlacklist = true;

        @Comment("Entity type ids used to limit random mob rolls")
        public ArrayList<Identifier> rollableMobs = new ArrayList<>(List.of(
                Identifier.parse("minecraft:illusioner"),
                Identifier.parse("minecraft:giant")
        ));

        @Comment("If true, rollableMobs is a blacklist. If false, rollableMobs is a whitelist")
        public boolean rollableMobsIsBlacklist = true;

        public boolean isAdvancementAllowed(Identifier id) {
            if (rollableAdvancements == null || rollableAdvancements.isEmpty()) {
                return true;
            }
            return rollableAdvancementsIsBlacklist != rollableAdvancements.contains(id);
        }

        public boolean isMobAllowed(Identifier id) {
            if (rollableMobs == null || rollableMobs.isEmpty()) {
                return true;
            }
            return rollableMobsIsBlacklist != rollableMobs.contains(id);
        }

        public ArrayList<Identifier> modifierBlacklist = new ArrayList<>() {{
            add(Identifier.fromNamespaceAndPath(Scavenger.MOD_ID, "none"));
        }};

        @Comment("Removes items from the pool after winning by adding or removing them from the rollableItems list")
        public boolean removeItemAfterWin = true;

        @Comment("Removes mobs from the pool after winning by adding or removing them from the rollableMobs list")
        public boolean removeMobAfterWin = true;

        @Comment("Removes advancements from the pool after winning by adding or removing them from the rollableAdvancements list")
        public boolean removeAdvancementAfterWin = true;

        @Comment("Skips the modifier wheel and creates the world immediately with no modifier")
        public boolean skipModifierWheel = false;
    }

    public static class ModifiersCategory {
        @Comment("Effect ids the Alchemist modifier can choose from")
        public ArrayList<Identifier> alchemistEffects = new ArrayList<>(List.of(
                Identifier.parse("minecraft:slowness"),
                Identifier.parse("minecraft:mining_fatigue"),
                Identifier.parse("minecraft:blindness"),
                Identifier.parse("minecraft:hunger"),
                Identifier.parse("minecraft:weakness"),
                Identifier.parse("minecraft:poison"),
                Identifier.parse("minecraft:bad_omen"),
                Identifier.parse("minecraft:darkness"),
                Identifier.parse("minecraft:infested")
        ));

        @Comment("Effect ids the Curse modifier can choose from every 30 seconds")
        public ArrayList<Identifier> curseEffects = new ArrayList<>(List.of(
                Identifier.parse("minecraft:slowness"),
                Identifier.parse("minecraft:mining_fatigue"),
                Identifier.parse("minecraft:blindness"),
                Identifier.parse("minecraft:hunger"),
                Identifier.parse("minecraft:weakness"),
                Identifier.parse("minecraft:poison"),
                Identifier.parse("minecraft:wither"),
                Identifier.parse("minecraft:levitation"),
                Identifier.parse("minecraft:bad_omen"),
                Identifier.parse("minecraft:darkness"),
                Identifier.parse("minecraft:infested")
        ));

        @Comment("Entity type ids the Spawner modifier will never spawn. All hostile mobs are allowed otherwise")
        public ArrayList<Identifier> spawnerBlacklist = new ArrayList<>(List.of(
                Identifier.parse("minecraft:wither"),
                Identifier.parse("minecraft:ender_dragon"),
                Identifier.parse("minecraft:warden"),
                Identifier.parse("minecraft:elder_guardian"),
                Identifier.parse("minecraft:illusioner"),
                Identifier.parse("minecraft:giant")
        ));
    }

    public static class MiscCategory {
        @Comment("Makes the Victory! title static instead of bobbing")
        public boolean staticVictoryTitle = false;
        @Comment("Moves the buttons on the world create screen horizontally")
        public int menuButtonsXOffset = 0;
        @Comment("Displays the selected item on the side of the screen")
        public boolean displayDebugSelectedItem = false;
        @Comment("Displays the selected advancement on the side of the screen")
        public boolean displayDebugSelectedAdvancement = false;
        @Comment("Displays the selected mob on the side of the screen")
        public boolean displayDebugSelectedMob = false;
        public boolean displayJustTheMobBall = false;
    }
}
