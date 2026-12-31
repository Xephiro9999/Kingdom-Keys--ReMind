package online.remind.remind.magic.attacks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public final class CrossSlashSequenceHandler {
    public static void start(ServerPlayer player, LivingEntity target, float damage) {
        BraverSequenceHandler.begin(player,target,damage,false);
    }
}
