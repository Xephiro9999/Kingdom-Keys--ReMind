package online.remind.remind.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import online.remind.remind.handler.SleepHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class SleepMovementMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void remind$sleepTravel(Vec3 input, CallbackInfo ci) {
        LivingEntity living = (LivingEntity) (Object) this;
        if (SleepHandler.isAsleep(living)) {
            SleepHandler.stopMotion(living);
            ci.cancel();
        }
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void remind$sleepJump(CallbackInfo ci) {
        if (SleepHandler.isAsleep((LivingEntity) (Object) this)) {
            ci.cancel();
        }
    }
}
