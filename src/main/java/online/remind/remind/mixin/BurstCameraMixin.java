package online.remind.remind.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface BurstCameraMixin {
    @Accessor("detached") void kkremind$detached(boolean value);
    @Invoker("setPosition") void kkremind$position(Vec3 position);
    @Invoker("setRotation") void kkremind$rotation(float yaw,float pitch,float roll);
}
