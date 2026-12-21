package online.remind.remind.mixin;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import online.kingdomkeys.kingdomkeys.network.cts.CSShotlockShot;
import online.remind.remind.handler.SleepHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** KK exposes no cancellable shotlock-cast event in the inspected 1.21.1 branch. */
@Mixin(value = CSShotlockShot.class, remap = false)
public abstract class SleepShotlockMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void remind$sleepShotlock(IPayloadContext context, CallbackInfo ci) {
        if (SleepHandler.isAsleep(context.player())) {
            ci.cancel();
        }
    }
}
