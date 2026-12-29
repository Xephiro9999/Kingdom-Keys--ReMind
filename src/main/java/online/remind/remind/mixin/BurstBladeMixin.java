package online.remind.remind.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import online.remind.remind.gunbreaker.LionBlade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class BurstBladeMixin {
    // The existing display transform and item origin are both on the stack here.
    @Inject(method="render",at=@At(value="INVOKE",
            target="Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"),require=0)
    private void kkremind$energy(ItemStack stack, ItemDisplayContext context, boolean left,
                                PoseStack pose, MultiBufferSource buffer, int light, int overlay,
                                BakedModel model, CallbackInfo ci) {
        if(context.firstPerson() || context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
            LionBlade.draw(stack,pose,buffer);
    }
}
