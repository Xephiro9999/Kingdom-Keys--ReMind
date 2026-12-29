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

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(
        modid = KingdomKeysReMind.MODID,
        bus = EventBusSubscriber.Bus.GAME
)
public class MonsterDefenseLoader
        extends SimpleJsonResourceReloadListener {

    private static final Gson GSON = new Gson();

    private static final Set<String> ELEMENTS = Set.of(
            "fire", "blizzard", "thunder", "water", "air", "light", "dark"
    );

    private record Stats(int defense, Map<String, Float> elements) {}

    private static volatile Map<String, Stats> defenses =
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
        Map<String, Stats> loadedDefenses = new HashMap<>();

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

                Map<String, Float> elements = new HashMap<>();
                if (json.has("elements")) {
                    if (json.get("elements").isJsonObject()) {
                        for (var field : json.getAsJsonObject("elements").entrySet()) {
                            String name = field.getKey();
                            JsonElement raw = field.getValue();
                            if (ELEMENTS.contains(name) && raw.isJsonPrimitive()
                                    && raw.getAsJsonPrimitive().isNumber()) {
                                float factor = raw.getAsFloat();
                                if (Float.isFinite(factor) && factor >= -10 && factor <= 10) {
                                    elements.put(name, factor);
                                    continue;
                                }
                            }
                            KingdomKeysReMind.LOGGER.warn("Ignoring invalid element {} in {}", name, id);
                        }
                    } else {
                        KingdomKeysReMind.LOGGER.warn("Expected an elements object in {}", id);
                    }
                }
                loadedDefenses.put(id.getPath(), new Stats(defense, Map.copyOf(elements)));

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
        Stats stats = defenses.get(monsterId);
        return stats == null ? fallback : stats.defense();
    }

    // Consume immune and absorbed hits before vanilla damage, DEF, counters and caps.
    public static boolean absorbOrBlock(LivingEntity target, float amount, Float factor) {
        if (factor == null || factor > 0.0F) return false;
        if (factor < 0.0F && amount > 0.0F && !target.level().isClientSide
                && !target.isDeadOrDying()) {
            target.heal(amount * -factor);
        }
        return true;
    }

    // A missing entry preserves the entity's original damage behavior.
    public static Float override(String id, DamageSource source) {
        Stats stats = defenses.get(id);
        if (stats == null || stats.elements().isEmpty() || source == null) return null;
        if (source.is(KKDamageTypes.FIRE)) return stats.elements().get("fire");
        if (source.is(KKDamageTypes.ICE)) return stats.elements().get("blizzard");
        if (source.is(KKDamageTypes.LIGHTNING)) return stats.elements().get("thunder");
        if (source.is(KKDamageTypes.WATER)) return stats.elements().get("water");
        if (source.is(KKDamageTypes.AIR)) return stats.elements().get("air");
        if (source.is(KKDamageTypes.LIGHT)) return stats.elements().get("light");
        if (source.is(KKDamageTypes.DARKNESS)) return stats.elements().get("dark");
        return null;
    }
}