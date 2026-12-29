package online.remind.remind.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import online.remind.remind.gunbreaker.BurstEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class BurstViewMixin {
    @Shadow public abstract Camera getMainCamera();

    // Apply after the call site so even an optional camera provider's early return is covered.
    @Inject(method="renderLevel",at=@At(value="INVOKE",shift=At.Shift.AFTER,
            target="Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V"),require=0)
    private void kkremind$burstView(CallbackInfo ci) {
        Camera camera=getMainCamera();
        BurstEffects.Shot shot=BurstEffects.shot(camera,camera.getEntity(),camera.getPartialTickTime());
        if(shot==null) return;
        BurstCameraMixin view=(BurstCameraMixin)(Object)camera;
        view.kkremind$detached(true);
        view.kkremind$position(shot.position());
        view.kkremind$rotation(shot.yaw(),shot.pitch(),shot.roll());
    }
}
