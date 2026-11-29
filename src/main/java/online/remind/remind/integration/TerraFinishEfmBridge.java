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

    private static void play(ServerPlayer player, TerraFinishEpicFightAnimations.Part part) {
        if (isEpicFightCombatMode(player)) {
            TerraFinishEpicFightAnimations.play(player, part);
        }
    }

    public static void playSpinOne(ServerPlayer player) {
        play(player, TerraFinishEpicFightAnimations.Part.SPIN_ONE);
    }

    public static void playSpinTwo(ServerPlayer player) {
        play(player, TerraFinishEpicFightAnimations.Part.SPIN_TWO);
    }

    public static void playRise(ServerPlayer player) {
        play(player, TerraFinishEpicFightAnimations.Part.RISE);
    }

    public static void playFall(ServerPlayer player) {
        play(player, TerraFinishEpicFightAnimations.Part.FALL);
    }

    public static void playImpact(ServerPlayer player) {
        play(player, TerraFinishEpicFightAnimations.Part.IMPACT);
    }
}
