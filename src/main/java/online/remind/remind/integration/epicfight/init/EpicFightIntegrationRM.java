package online.remind.remind.integration.epicfight.init;

import net.neoforged.bus.api.IEventBus;

public class EpicFightIntegrationRM {

    public static void playBurst(net.minecraft.server.level.ServerPlayer player) {
        RageAnimations.playBurst(player);
    }

    public static void playRiskcharge(net.minecraft.server.level.ServerPlayer player) {
        RageAnimations.playRiskcharge(player);
    }

    public static void initIntegrationRM(IEventBus modEventBus) {
        modEventBus.addListener(GunbladeAnimations::register);
        yesman.epicfight.api.event.EpicFightEventHooks.Player.CAST_SKILL.registerEvent(RageAnimations::allowFall);
        yesman.epicfight.api.event.EpicFightEventHooks.Player.COMBO_ATTACK.registerEvent(RageAnimations::onAttack);
        EpicRMWeapons.WEAPONS.register(modEventBus);
        EpicRMConditionals.CONDITIONALS.register(modEventBus);
        EpicRMModifiers.WEAPON_MODIFIERS.register(modEventBus);
        EpicRMMovesets.MOVESETS.register(modEventBus);
    }
}
