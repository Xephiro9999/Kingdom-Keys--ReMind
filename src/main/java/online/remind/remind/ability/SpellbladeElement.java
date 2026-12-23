package online.remind.remind.ability;

import online.kingdomkeys.kingdomkeys.ability.ModAbilities;
import online.kingdomkeys.kingdomkeys.data.PlayerData;

/** Matches the server-side Spellblade rule: a unique highest boost of at least four. */
public enum SpellbladeElement {
    NONE, FIRE, BLIZZARD, THUNDER, WATER, LIGHT, DARK;

    private static final int REQUIRED_BOOSTS = 4;
    private static final SpellbladeElement[] BOOST_ORDER = {
            FIRE, BLIZZARD, THUNDER, WATER, LIGHT, DARK
    };

    public static SpellbladeElement resolve(PlayerData data) {
        if (data == null || !data.isAbilityEquipped(ModAbilitiesRM.SPELLBLADE)) {
            return NONE;
        }

        int[] counts = {
                data.getNumberOfAbilitiesEquipped(ModAbilities.FIRE_BOOST),
                data.getNumberOfAbilitiesEquipped(ModAbilities.BLIZZARD_BOOST),
                data.getNumberOfAbilitiesEquipped(ModAbilities.THUNDER_BOOST),
                data.getNumberOfAbilitiesEquipped(ModAbilities.WATER_BOOST),
                data.getNumberOfAbilitiesEquipped(ModAbilitiesRM.LIGHT_BOOST),
                data.getNumberOfAbilitiesEquipped(ModAbilitiesRM.DARKNESS_BOOST)
        };
        return strongest(counts);
    }

    private static SpellbladeElement strongest(int[] counts) {
        int max = 0;
        int selected = -1;
        boolean tied = false;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > max) {
                max = counts[i];
                selected = i;
                tied = false;
            } else if (counts[i] == max) {
                tied = true;
            }
        }
        return max >= REQUIRED_BOOSTS && !tied && selected >= 0 ? BOOST_ORDER[selected] : NONE;
    }
}
