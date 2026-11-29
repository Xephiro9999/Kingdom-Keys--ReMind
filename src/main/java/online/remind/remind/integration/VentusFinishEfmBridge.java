package online.remind.remind.integration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.integration.epicfight.RMEpicFightAnimationHelper;
import online.remind.remind.integration.epicfight.VentusFinishEpicFightAnimations;

/** Only invokes Epic Fight code when it is installed and in combat mode. */
public final class VentusFinishEfmBridge {
    private VentusFinishEfmBridge() {}

    public static boolean isEpicFightCombatMode(Player player) {
        return player != null && KingdomKeysReMind.efmLoaded
                && RMEpicFightAnimationHelper.isEpicFightMode(player);
    }

    public static void playHit(ServerPlayer player, int hitIndex) {
        if (isEpicFightCombatMode(player)) {
            VentusFinishEpicFightAnimations.play(player, hitIndex);
        }
    }
}
