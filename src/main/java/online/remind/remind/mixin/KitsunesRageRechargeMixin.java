package online.remind.remind.mixin;

import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.remind.remind.handler.KitsunesRageHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = PlayerData.class, remap = false)
public abstract class KitsunesRageRechargeMixin {

    @ModifyVariable(
            method = "setRecharge(Z)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            require = 1,
            remap = false
    )
    private boolean remind$kitsuneRechargeSet(boolean requested) {

        PlayerData data = (PlayerData) (Object) this;

        return requested
                && !KitsunesRageHandler.isActive(data);
    }
}