package online.remind.remind.integration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.integration.epicfight.HeatGoldFinishEpicFightAnimations;
import online.remind.remind.integration.epicfight.RMEpicFightAnimationHelper;

/** Only reference EFM-only classes when EFM is installed and in combat mode. */
public final class HeatGoldFinishEfmBridge {
    private HeatGoldFinishEfmBridge() {}

    public static boolean isEpicFightCombatMode(Player player) {
        return player != null && KingdomKeysReMind.efmLoaded
                && RMEpicFightAnimationHelper.isEpicFightMode(player);
    }

    public static void playHeatSlash(ServerPlayer player, int style) {
        if (isEpicFightCombatMode(player))
            HeatGoldFinishEpicFightAnimations.playHeatSlash(player, style);
    }

    public static void playGoldRush(ServerPlayer player, int style) {
        if (isEpicFightCombatMode(player))
            HeatGoldFinishEpicFightAnimations.playGoldRush(player, style);
    }
}
