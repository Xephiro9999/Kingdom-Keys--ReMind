package online.remind.remind.integration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.integration.epicfight.RMEpicFightAnimationHelper;
import online.remind.remind.integration.epicfight.TerraFinishEpicFightAnimations;

public final class TerraFinishEfmBridge {
    private TerraFinishEfmBridge() {}

    public static boolean isEpicFightCombatMode(Player player) {
        return player != null
                && KingdomKeysReMind.efmLoaded
                && RMEpicFightAnimationHelper.isEpicFightMode(player);
    }

    public static void playSpinOne(ServerPlayer player) {
        if (isEpicFightCombatMode(player)) {
            TerraFinishEpicFightAnimations.play(player, TerraFinishEpicFightAnimations.Part.SPIN_ONE);
        }
    }

    public static void playSpinTwo(ServerPlayer player) {
        if (isEpicFightCombatMode(player)) {
            TerraFinishEpicFightAnimations.play(player, TerraFinishEpicFightAnimations.Part.SPIN_TWO);
        }
    }

    public static void playRise(ServerPlayer player) {
        if (isEpicFightCombatMode(player)) {
            TerraFinishEpicFightAnimations.play(player, TerraFinishEpicFightAnimations.Part.RISE);
        }
    }

    public static void playFall(ServerPlayer player) {
        if (isEpicFightCombatMode(player)) {
            TerraFinishEpicFightAnimations.play(player, TerraFinishEpicFightAnimations.Part.FALL);
        }
    }

    public static void playImpact(ServerPlayer player) {
        if (isEpicFightCombatMode(player)) {
            TerraFinishEpicFightAnimations.play(player, TerraFinishEpicFightAnimations.Part.IMPACT);
        }
    }
}
