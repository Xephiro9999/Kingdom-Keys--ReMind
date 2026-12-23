package online.remind.remind.ngplus;

import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class NGPlusRewardDataDeserializer
        implements JsonDeserializer<NGPlusRewardData> {

    @Override
    public NGPlusRewardData deserialize(
            JsonElement json,
            Type typeOfT,
            JsonDeserializationContext context
    ) throws JsonParseException {

        JsonObject root = json.getAsJsonObject();

        int version = root.has("version")
                ? root.get("version").getAsInt()
                : 1;

        if (version != 1) {
            throw new JsonParseException(
                    "Unsupported NG+ data version: " + version
            );
        }

        if (!root.has("choice")) {
            throw new JsonParseException("Missing NG+ choice");
        }

        String choice = root.get("choice")
                .getAsString()
                .toUpperCase(Locale.ROOT);

        if (!NGPlusRewardData.CHOICES.contains(choice)) {
            throw new JsonParseException(
                    "Unknown NG+ choice: " + choice
            );
        }

        JsonObject cycles = root.getAsJsonObject("cycles");

        if (cycles == null) {
            throw new JsonParseException(
                    "Missing NG+ cycles object"
            );
        }

        NGPlusRewardData data = new NGPlusRewardData();

        for (Map.Entry<String, JsonElement> entry : cycles.entrySet()) {

            int cycle = parseCycle(entry.getKey());
            data.setRewards(choice, cycle, readAbilities(entry.getValue().getAsJsonObject()));
        }

        return data;
    }

    private static int parseCycle(String key) {
        int cycle;
        try {
            cycle = Integer.parseInt(key);
        } catch (NumberFormatException e) {
            throw new JsonParseException("Invalid NG+ cycle: " + key, e);
        }

        if (cycle < 1) {
            throw new JsonParseException("NG+ cycles must be at least 1");
        }
        return cycle;
    }

    private static List<NGPlusRewardData.Reward> readAbilities(JsonObject cycleData) {
        if (!cycleData.has("abilities")) {
            return List.of();
        }

        List<NGPlusRewardData.Reward> abilities = new ArrayList<>();
        for (JsonElement element : cycleData.getAsJsonArray("abilities")) {
            JsonObject ability = element.getAsJsonObject();
            String name = ability.get("id").getAsString();
            ResourceLocation id = ResourceLocation.tryParse(name);
            if (id == null) {
                throw new JsonParseException("Invalid ability ID: " + name);
            }

            boolean unique = !ability.has("unique") || ability.get("unique").getAsBoolean();
            abilities.add(new NGPlusRewardData.Reward(id, unique));
        }
        return abilities;
    }
}
