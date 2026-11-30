package online.remind.remind.integration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.integration.epicfight.LevelTwoFinishEpicFightAnimations;
import online.remind.remind.integration.epicfight.RMEpicFightAnimationHelper;

/** Isolate optional Epic Fight visual calls from the common sequence handler. */
public final class LevelTwoFinishEfmBridge {
    private LevelTwoFinishEfmBridge() {}

    public static boolean isEpicFightCombatMode(Player player) {
        return player != null && KingdomKeysReMind.efmLoaded
                && RMEpicFightAnimationHelper.isEpicFightMode(player);
    }

    public static void playRisingRock(ServerPlayer player, int phase) {
        if (isEpicFightCombatMode(player)) {
            LevelTwoFinishEpicFightAnimations.playRisingRock(player, phase);
        }
    }

    /** Called on the physical client and server; safe with optional Epic Fight. */
    public static void prepareStationaryAirFlair() {
        if (KingdomKeysReMind.efmLoaded) {
            LevelTwoFinishEpicFightAnimations.prepareStationaryAirFlair();
        }
    }

    public static void playAirFlair(ServerPlayer player) {
        if (isEpicFightCombatMode(player)) {
            LevelTwoFinishEpicFightAnimations.playAirFlair(player);
        }
    }

    public static void playMagicPulse(ServerPlayer player, int phase) {
        if (isEpicFightCombatMode(player)) {
            LevelTwoFinishEpicFightAnimations.playMagicPulse(player, phase);
        }
    }
}
