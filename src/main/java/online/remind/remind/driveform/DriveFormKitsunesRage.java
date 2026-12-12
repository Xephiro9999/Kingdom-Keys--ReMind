package online.remind.remind.driveform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.driveform.DriveForm;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.ability.ModAbilitiesRM;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID)
public class DriveFormKitsunesRage extends DriveForm {
    public DriveFormKitsunesRage(ResourceLocation registryName, int order,
                                 ResourceLocation skinRL, boolean hasKeychain, boolean baseGrowthAbilities) {
        super(registryName, order, hasKeychain, baseGrowthAbilities);
        this.color = new float[]{0.75F, 0.55F, 0.05F};
        this.skinRL = skinRL;
    }

    @Override
    public boolean displayInCommandMenu(Player player) {
        PlayerData data = PlayerData.get(player);
        return data != null && data.isAbilityEquipped(ModAbilitiesRM.FLAME_MIRAGE);
    }

    @SubscribeEvent
    public static void getKitsunesRageXP(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        PlayerData data = PlayerData.get(player);
        if (data == null || !data.isFormActive(ModDriveFormsRM.KITSUNES_RAGE)) return;
        ResourceLocation id = data.getActiveDriveForm();
        int oldXP = data.getDriveFormExp(id);
        data.setDriveFormExp(player, id, oldXP + 1);
        PacketHandler.sendTo(new SCSyncPlayerData(player), player);

    }

    @Override
    public void endDrive(Player player) {
        super.endDrive(player);
    }
}
