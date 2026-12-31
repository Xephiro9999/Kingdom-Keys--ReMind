package online.remind.remind.integration.epicfight.init;

import online.kingdomkeys.kingdomkeys.KingdomKeys;
import online.kingdomkeys.kingdomkeys.integration.epicfight.enums.KKStyles;
import online.kingdomkeys.kingdomkeys.integration.epicfight.init.EpicKKWeapons;
import online.kingdomkeys.kingdomkeys.integration.epicfight.init.KKMoveSets;
import online.kingdomkeys.kingdomkeys.integration.epicfight.init.KKProviderConditionals;
import online.remind.remind.KingdomKeysReMind;
import yesman.epicfight.EpicFight;
import yesman.epicfight.api.ex_cap.data.modifier.WeaponModifier;
import yesman.epicfight.registry.deferred.ModifierRegister;
import yesman.epicfight.registry.deferred.holders.DeferredModifier;
import yesman.epicfight.registry.entries.EpicFightItemCapabilityPresets;

public class EpicRMModifiers {
    public static final ModifierRegister WEAPON_MODIFIERS = ModifierRegister.create(KingdomKeysReMind.MODID);

    public static final DeferredModifier FIST_MODIFIER = WEAPON_MODIFIERS.registerModifier("fist",
            () -> WeaponModifier.builder()
                    .target(EpicFightItemCapabilityPresets.FIST)
                    .addMovesetModifier(RMStyle.RAGE_FORM, EpicRMMovesets.RAGE_FORM_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.RAGE_FORM_STYLE)
                    .addConditionalModifier(KKProviderConditionals.ANTI_FORM_STYLE)
    );
    public static final DeferredModifier KEYBLADE_MODIFIER = WEAPON_MODIFIERS.registerModifier("kk_keyblade",
            () -> WeaponModifier.builder()
                    .target(EpicKKWeapons.KEYBLADE)
                    .addMovesetModifier(RMStyle.RAGE_FORM, EpicRMMovesets.RAGE_FORM_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.RAGE_FORM_STYLE)
                    .addMovesetModifier(RMStyle.TWILIGHT_FORM, EpicRMMovesets.TWILIGHT_FORM_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.TWILIGHT_FORM_STYLE)
                    .addMovesetModifier(RMStyle.DARK_FORM, EpicRMMovesets.DARK_FORM_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.DARK_FORM_STYLE)
                    .addMovesetModifier(RMStyle.LIGHT_FORM, EpicRMMovesets.LIGHT_FORM_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.LIGHT_FORM_STYLE)
                    // FIRESTORM variants
                    .addMovesetModifier(RMStyle.FIRESTORM_AQUA, EpicRMMovesets.FIRESTORM_AQUA_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.FIRESTORM_AQUA_STYLE)
                    .addMovesetModifier(RMStyle.FIRESTORM_VENTUS, EpicRMMovesets.FIRESTORM_VENTUS_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.FIRESTORM_VENTUS_STYLE)
                    .addMovesetModifier(RMStyle.FIRESTORM, EpicRMMovesets.FIRESTORM_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.FIRESTORM_STYLE)
                    // DIAMOND_DUST variants
                    .addMovesetModifier(RMStyle.DIAMOND_DUST_VENTUS, EpicRMMovesets.DIAMOND_DUST_VENTUS_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.DIAMOND_DUST_VENTUS_STYLE)
                    .addMovesetModifier(RMStyle.DIAMOND_DUST_TERRA, EpicRMMovesets.DIAMOND_DUST_TERRA_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.DIAMOND_DUST_TERRA_STYLE)
                    .addMovesetModifier(RMStyle.DIAMOND_DUST, EpicRMMovesets.DIAMOND_DUST_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.DIAMOND_DUST_STYLE)
                    // THUNDER_BOLT variants
                    .addMovesetModifier(RMStyle.THUNDER_BOLT_AQUA, EpicRMMovesets.THUNDER_BOLT_AQUA_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.THUNDER_BOLT_AQUA_STYLE)
                    .addMovesetModifier(RMStyle.THUNDER_BOLT_TERRA, EpicRMMovesets.THUNDER_BOLT_TERRA_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.THUNDER_BOLT_TERRA_STYLE)
                    .addMovesetModifier(RMStyle.THUNDER_BOLT, EpicRMMovesets.THUNDER_BOLT_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.THUNDER_BOLT_STYLE)
                    .addMovesetModifier(RMStyle.FEVER_PITCH, EpicRMMovesets.FEVER_PITCH_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.FEVER_PITCH_STYLE)
                    .addMovesetModifier(RMStyle.SPELLWEAVER, EpicRMMovesets.SPELLWEAVER_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.SPELLWEAVER_STYLE)
                    .addMovesetModifier(RMStyle.DARK_IMPULSE, EpicRMMovesets.DARK_IMPULSE_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.DARK_IMPULSE_STYLE)
                    .addMovesetModifier(RMStyle.CRITICAL_IMPACT, EpicRMMovesets.CRITICAL_IMPACT_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.CRITICAL_IMPACT_STYLE)
                    .addMovesetModifier(RMStyle.EX_SOLDIER, EpicRMMovesets.EX_SOLDIER_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.EX_SOLDIER_STYLE)
                    .addMovesetModifier(RMStyle.XEPHIRO_SINGLE, EpicRMMovesets.XEPHIRO_1HAND_MOVESET)
                    .addConditionalModifier(EpicRMConditionals.XEPHIRO_STYLE)

    );

}
