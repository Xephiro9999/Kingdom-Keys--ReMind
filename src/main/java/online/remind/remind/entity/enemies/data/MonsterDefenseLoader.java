package online.remind.remind.entity.enemies.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import online.remind.remind.KingdomKeysReMind;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(
        modid = KingdomKeysReMind.MODID,
        bus = EventBusSubscriber.Bus.GAME
)
public class MonsterDefenseLoader
        extends SimpleJsonResourceReloadListener {

    private static final Gson GSON = new Gson();

    private static volatile Map<String, Integer> defenses =
            Map.of();

    public MonsterDefenseLoader() {
        super(GSON, "monster_stats");
    }

    @SubscribeEvent
    public static void register(AddReloadListenerEvent event) {
        event.addListener(new MonsterDefenseLoader());
    }

    @Override
    protected void apply(
            Map<ResourceLocation, JsonElement> jsonFiles,
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {
        Map<String, Integer> loadedDefenses = new HashMap<>();

        for (var entry : jsonFiles.entrySet()) {
            ResourceLocation id = entry.getKey();

            if (!id.getNamespace().equals(KingdomKeysReMind.MODID)) {
                continue;
            }

            try {
                JsonObject json = entry.getValue().getAsJsonObject();

                JsonElement value = json.get("defense");

                if (value == null
                        || !value.isJsonPrimitive()
                        || !value.getAsJsonPrimitive().isNumber()) {
                    throw new IllegalArgumentException(
                            "Missing or invalid defense value"
                    );
                }

                int defense = value.getAsBigDecimal().intValueExact();

                if (defense < 0 || defense > 9999) {
                    throw new IllegalArgumentException(
                            "Defense must be between 0 and 9999"
                    );
                }

                loadedDefenses.put(id.getPath(), defense);

            } catch (RuntimeException exception) {
                KingdomKeysReMind.LOGGER.error(
                        "Failed to load monster defense for {}",
                        id,
                        exception
                );
            }
        }

        defenses = Map.copyOf(loadedDefenses);

        KingdomKeysReMind.LOGGER.info(
                "Loaded {} monster defense definitions",
                defenses.size()
        );
    }

    public static int getDefense(String monsterId, int fallback) {
        return defenses.getOrDefault(monsterId, fallback);
    }
}