package online.remind.remind.ngplus;

import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NGPlusRewardData {

    static final List<String> CHOICES = List.of("COMMON", "WARRIOR", "MYSTIC", "GUARDIAN");

    public record Reward(
            ResourceLocation ability,
            boolean unique
    ) {}

    private final Map<String, Map<Integer, List<Reward>>> rewards =
            new HashMap<>();

    public void setRewards(
            String choice,
            int cycle,
            List<Reward> abilities
    ) {
        rewards.computeIfAbsent(choice, key -> new HashMap<>())
                .put(cycle, List.copyOf(abilities));
    }

    public List<Reward> getRewards(String choice, int cycle) {
        return rewards
                .getOrDefault(choice, Map.of())
                .getOrDefault(cycle, List.of());
    }

    public void merge(NGPlusRewardData other) {
        for (var choiceEntry : other.rewards.entrySet()) {
            for (var cycleEntry : choiceEntry.getValue().entrySet()) {
                setRewards(
                        choiceEntry.getKey(),
                        cycleEntry.getKey(),
                        cycleEntry.getValue()
                );
            }
        }
    }

    public int countRewards() {
        int total = 0;

        for (var cycles : rewards.values()) {
            for (var abilities : cycles.values()) {
                total += abilities.size();
            }
        }

        return total;
    }
}
