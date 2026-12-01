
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

        if (!List.of("COMMON", "WARRIOR", "MYSTIC", "GUARDIAN")
                .contains(choice)) {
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

            int cycle;

            try {
                cycle = Integer.parseInt(entry.getKey());
            } catch (NumberFormatException e) {
                throw new JsonParseException(
                        "Invalid NG+ cycle: " + entry.getKey(), e
                );
            }

            if (cycle < 1) {
                throw new JsonParseException(
                        "NG+ cycles must be at least 1"
                );
            }

            JsonObject cycleData = entry.getValue().getAsJsonObject();
            List<NGPlusRewardData.Reward> abilities =
                    new ArrayList<>();

            if (cycleData.has("abilities")) {
                JsonArray array =
                        cycleData.getAsJsonArray("abilities");

                for (JsonElement element : array) {

                    JsonObject abilityData =
                            element.getAsJsonObject();

                    String idString =
                            abilityData.get("id").getAsString();

                    ResourceLocation id =
                            ResourceLocation.tryParse(idString);

                    if (id == null) {
                        throw new JsonParseException(
                                "Invalid ability ID: " + idString
                        );
                    }

                    boolean unique =
                            !abilityData.has("unique")
                                    || abilityData.get("unique").getAsBoolean();

                    abilities.add(
                            new NGPlusRewardData.Reward(id, unique)
                    );
                }
            }

            data.setRewards(choice, cycle, abilities);
        }

        return data;
    }
}
