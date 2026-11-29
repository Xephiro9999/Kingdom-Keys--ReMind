package online.remind.remind.integration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.integration.epicfight.AquaFinishEpicFightAnimations;
import online.remind.remind.integration.epicfight.RMEpicFightAnimationHelper;

/** Keep Epic Fight-only references out of the common finish handler. */
public final class AquaFinishEfmBridge {
    private AquaFinishEfmBridge() {}

    public static boolean isEpicFightCombatMode(Player player) {
        return player != null && KingdomKeysReMind.efmLoaded
                && RMEpicFightAnimationHelper.isEpicFightMode(player);
    }

    public static void playCast(ServerPlayer player, int phase) {
        if (isEpicFightCombatMode(player)) {
            AquaFinishEpicFightAnimations.play(player, phase);
        }
    }
}
