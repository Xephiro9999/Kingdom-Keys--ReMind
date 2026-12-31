package online.remind.remind.integration.epicfight;

import net.minecraft.server.level.ServerPlayer;

public final class LevelTwoFinishEpicFightAnimations {
    private LevelTwoFinishEpicFightAnimations() {}

    public static void playRisingRock(ServerPlayer player, int phase) {
        BbsFinishAnimations.play(player, phase == 0 ? BbsFinishAnimations.terra : BbsFinishAnimations.landing);
    }

    public static void playAirFlair(ServerPlayer player) {
        BbsFinishAnimations.play(player, BbsFinishAnimations.ventus);
    }

    public static void playMagicPulse(ServerPlayer player, int phase) {
        if (phase == 0) BbsFinishAnimations.play(player, BbsFinishAnimations.aqua);
    }
}
