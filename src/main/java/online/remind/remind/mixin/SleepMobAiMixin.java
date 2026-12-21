package online.remind.remind.mixin;

import net.minecraft.world.entity.Mob;
import online.remind.remind.handler.SleepHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pauses AI without touching the mob's persistent NoAI flag. */
@Mixin(Mob.class)
public abstract class SleepMobAiMixin {
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void remind$sleepAi(CallbackInfo ci) {
        if (SleepHandler.isAsleep((Mob) (Object) this)) {
            ci.cancel();
        }
    }
}
