package online.remind.remind.mixin;

import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.handler.EntityEvents;
import online.remind.remind.ability.ModAbilitiesRM;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = EntityEvents.class, remap = false)
public abstract class EntityEventsMixin {

    @Redirect(
            method = "hitEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lonline/kingdomkeys/kingdomkeys/data/PlayerData;addMP(D)V"
            ),
            require = 1
    )
    private void remind$handleMPRage(
            PlayerData playerData,
            double amount
    ) {

        // MP Shield handles its own MP Rage recovery.
        if (playerData.isAbilityEquipped(ModAbilitiesRM.MP_SHIELD)
                && playerData.getMP() > 0
                && !playerData.getRecharge()) {
            return;
        }

        // Preserve normal MP Rage functionality.
        playerData.addMP(amount);
    }
}