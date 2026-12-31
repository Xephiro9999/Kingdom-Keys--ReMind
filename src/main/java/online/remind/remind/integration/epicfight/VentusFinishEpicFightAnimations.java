package online.remind.remind.integration.epicfight;

import net.minecraft.server.level.ServerPlayer;

public final class VentusFinishEpicFightAnimations {
    private VentusFinishEpicFightAnimations() {}

    public static void play(ServerPlayer player, int phase) {
        // Later hit cues are already in the same clip.
        if (phase == 0) BbsFinishAnimations.play(player, BbsFinishAnimations.ventus);
    }
}
