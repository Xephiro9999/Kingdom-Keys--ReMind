package online.remind.remind.integration.epicfight;

import net.minecraft.server.level.ServerPlayer;
import online.remind.remind.integration.epicfight.init.CommandStyleAnimations;

public final class EpicFightBraver {
    public static void play(ServerPlayer player, int phase) {
        CommandStyleAnimations.play(player, "ex_braver_b");
    }
}
