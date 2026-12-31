package online.remind.remind.integration.epicfight;

import net.minecraft.server.level.ServerPlayer;

public final class HeatGoldFinishEpicFightAnimations {
    private HeatGoldFinishEpicFightAnimations() {}

    public static void playHeatSlash(ServerPlayer player, int style) {
        BbsFinishAnimations.play(player, switch (style) {
            case 1 -> BbsFinishAnimations.heat1;
            case 2 -> BbsFinishAnimations.heat2;
            default -> BbsFinishAnimations.heat0;
        });
    }

    public static void playGoldRush(ServerPlayer player, int style) {
        BbsFinishAnimations.play(player, switch (style) {
            case 1 -> BbsFinishAnimations.gold1;
            case 2 -> BbsFinishAnimations.gold2;
            default -> BbsFinishAnimations.gold0;
        });
    }
}
