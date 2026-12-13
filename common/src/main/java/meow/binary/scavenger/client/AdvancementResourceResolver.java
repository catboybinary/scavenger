package meow.binary.scavenger.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import meow.binary.scavenger.data.AdvancementEntry;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Resolves advancement display data from the data resources available to the client.
 * <p>
 * The client is normally only sent the advancements the local player can currently see, so
 * {@code ClientAdvancements} is not enough to display a run target. This resolver reads the
 * {@code advancement/<path>.json} files straight from the selected resource/data packs
 * (vanilla, mods and enabled resource packs) so the display info can be resolved without a
 * server connection, e.g. on the title screen.
 */
public final class AdvancementResourceResolver {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ADVANCEMENT_DIRECTORY = "advancement";

    private static final Map<Identifier, Optional<AdvancementEntry>> CACHE = new HashMap<>();

    private static @Nullable ResourceManager serverDataManager;
    private static Collection<String> loadedPackIds = List.of();

    private AdvancementResourceResolver() {
    }

    /**
     * Returns the advancement display data if the advancement can be found in the client's data packs.
     */
    public static @Nullable AdvancementEntry resolve(Identifier id) {
        if (serverDataManager() == null) {
            // Packs are not available yet; do not cache a miss.
            return null;
        }

        return CACHE.computeIfAbsent(id, AdvancementResourceResolver::load).orElse(null);
    }

    private static void closeManager() {
        if (serverDataManager instanceof CloseableResourceManager closeable) {
            closeable.close();
        }
        serverDataManager = null;
    }

    private static Optional<AdvancementEntry> load(Identifier id) {
        ResourceManager manager = serverDataManager();
        if (manager == null) {
            return Optional.empty();
        }

        Identifier location = Identifier.fromNamespaceAndPath(
                id.getNamespace(), ADVANCEMENT_DIRECTORY + "/" + id.getPath() + ".json");
        Optional<Resource> resource = manager.getResource(location);
        if (resource.isEmpty()) {
            return Optional.empty();
        }

        try (BufferedReader reader = resource.get().openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);
            if (!json.isJsonObject()) {
                return Optional.empty();
            }

            JsonElement displayElement = json.getAsJsonObject().get("display");
            if (displayElement == null || !displayElement.isJsonObject()) {
                return Optional.empty();
            }

            RegistryOps<JsonElement> ops = registryOps();
            return Optional.of(parseDisplay(id, displayElement.getAsJsonObject(), ops));
        } catch (Exception exception) {
            LOGGER.warn("Failed to read advancement display data for {}", id, exception);
            return Optional.empty();
        }
    }

    private static AdvancementEntry parseDisplay(Identifier id, JsonObject display, RegistryOps<JsonElement> ops) {
        Component name = decode(ComponentSerialization.CODEC, display.get("title"), ops)
                .orElseGet(() -> Component.literal(id.toString()));
        Component description = decode(ComponentSerialization.CODEC, display.get("description"), ops)
                .orElseGet(Component::empty);
        AdvancementType type = decode(AdvancementType.CODEC, display.get("frame"), ops)
                .orElse(AdvancementType.TASK);
        ItemStack icon = decode(ItemStackTemplate.CODEC, display.get("icon"), ops)
                .map(ItemStackTemplate::create)
                .orElseGet(() -> parseIconFallback(display.get("icon")));

        return new AdvancementEntry(id, type, name, description, icon);
    }

    private static <T> Optional<T> decode(Codec<T> codec, @Nullable JsonElement element, RegistryOps<JsonElement> ops) {
        if (element == null || element.isJsonNull()) {
            return Optional.empty();
        }

        return codec.parse(ops, element).result();
    }

    /**
     * Fallback for icons that cannot be decoded through the item registry (for example an item that is
     * not present on the client). Only the id and count are taken from the json.
     */
    private static ItemStack parseIconFallback(@Nullable JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return ItemStack.EMPTY;
        }

        String itemIdText = null;
        int count = 1;

        if (element.isJsonPrimitive()) {
            itemIdText = element.getAsString();
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            JsonElement idElement = object.get("id");
            if (idElement != null && idElement.isJsonPrimitive()) {
                itemIdText = idElement.getAsString();
            }

            JsonElement countElement = object.get("count");
            if (countElement != null && countElement.isJsonPrimitive()) {
                try {
                    count = Mth.clamp(countElement.getAsInt(), 1, 99);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        if (itemIdText == null) {
            return ItemStack.EMPTY;
        }

        Identifier itemId = Identifier.tryParse(itemIdText);
        if (itemId == null) {
            return ItemStack.EMPTY;
        }

        int iconCount = count;
        return BuiltInRegistries.ITEM.getOptional(itemId)
                .map(item -> new ItemStack(item, iconCount))
                .orElse(ItemStack.EMPTY);
    }

    private static RegistryOps<JsonElement> registryOps() {
        RegistryAccess.Frozen access = null;
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener connection = minecraft.getConnection();
        if (connection != null) {
            access = connection.registryAccess();
        } else {
            MinecraftServer server = minecraft.getSingleplayerServer();
            if (server != null) {
                access = server.registryAccess();
            }
        }

        if (access == null) {
            access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        }

        return RegistryOps.create(JsonOps.INSTANCE, access);
    }

    /**
     * Builds a resource manager for the {@code data} directory out of the packs the client has selected.
     * The client resource manager only exposes {@code assets}, so it cannot be used here.
     */
    private static @Nullable ResourceManager serverDataManager() {
        Minecraft minecraft = Minecraft.getInstance();
        PackRepository repository = minecraft.getResourcePackRepository();

        Collection<String> packIds = repository.getSelectedIds();
        if (serverDataManager == null || !packIds.equals(loadedPackIds)) {
            try {
                closeManager();
                serverDataManager = new MultiPackResourceManager(PackType.SERVER_DATA, repository.openAllSelected());
                loadedPackIds = packIds;
                CACHE.clear();
            } catch (Exception exception) {
                LOGGER.warn("Failed to open client packs as server data resources", exception);
                closeManager();
                return null;
            }
        }

        return serverDataManager;
    }
}
