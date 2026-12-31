package online.remind.remind.reactioncommands;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.reactioncommands.ReactionCommand;
import online.remind.remind.capabilities.ModDataRM;
import online.remind.remind.driveform.ModDriveFormsRM;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.finishcommands.RagingBurstSequence;

public class RagingBurstRC extends ReactionCommand {
    public RagingBurstRC(ResourceLocation registryName, boolean constantCheck) {
        super(registryName, constantCheck, -1);
    }

    @Override
    public void onUse(Player player, LivingEntity target, LivingEntity source) {
        if (player instanceof ServerPlayer server && conditionsToAppear(server, target))
            RagingBurstSequence.start(server);
    }

    @Override
    public boolean conditionsToAppear(Player player, LivingEntity target) {
        var data = PlayerData.get(player);
        var global = ModDataRM.getGlobal(player);
        return player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && data != null && data.isFormActive(ModDriveFormsRM.RAGE)
                && global != null && global.getRiskchargeCount() == 3
                && global.getRCCooldownTicks() == 0
                && !player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
    }
}
