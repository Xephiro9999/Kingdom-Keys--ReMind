package online.remind.remind.integration;

import net.minecraft.server.level.ServerPlayer;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.integration.epicfight.RMEpicFightAnimationHelper;


public final class TerraFinishEfmBridge {
    private TerraFinishEfmBridge() {}

    public static boolean isEpicFightCombatMode(ServerPlayer player) {
        return player != null
                && KingdomKeysReMind.efmLoaded
                && RMEpicFightAnimationHelper.isEpicFightMode(player);
    }
}
