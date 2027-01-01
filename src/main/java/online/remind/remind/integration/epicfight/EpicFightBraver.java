package online.remind.remind.integration.epicfight;

import net.minecraft.server.level.ServerPlayer;
import online.remind.remind.integration.epicfight.init.CommandStyleAnimations;

public final class EpicFightBraver {
    public static void play(ServerPlayer player, int phase) {
        CommandStyleAnimations.play(player, phase == 3 ? "ex_braver_c" : "ex_braver_b");
    }
}
