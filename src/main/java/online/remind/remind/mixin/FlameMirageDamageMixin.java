package online.remind.remind.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import online.remind.remind.handler.FlameMirageHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class FlameMirageDamageMixin {
    @Inject(method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("HEAD"), cancellable = true)
    private void remind$convertMirageDamage(DamageSource source, float amount,
                                            CallbackInfoReturnable<Boolean> cir) {
        Boolean result = FlameMirageHandler.tryConvertOutgoing(
                (LivingEntity) (Object) this, source, amount);
        if (result != null) cir.setReturnValue(result);
    }
}
