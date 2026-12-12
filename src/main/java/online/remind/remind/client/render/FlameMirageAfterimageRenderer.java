package online.remind.remind.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import online.remind.remind.entity.effects.FlameMirageAfterimageEntity;

public final class FlameMirageAfterimageRenderer extends EntityRenderer<FlameMirageAfterimageEntity> {
    private final ModelPart wideRoot, slimRoot;
    private final PlayerModel<LivingEntity> wide, slim;

    public FlameMirageAfterimageRenderer(EntityRendererProvider.Context context) {
        super(context);
        wideRoot = context.bakeLayer(ModelLayers.PLAYER);
        slimRoot = context.bakeLayer(ModelLayers.PLAYER_SLIM);
        wide = new PlayerModel<>(wideRoot, false);
        slim = new PlayerModel<>(slimRoot, true);
        shadowRadius = 0.0F;
    }

    private PlayerSkin skin(FlameMirageAfterimageEntity entity) {
        CompoundTag data = entity.snapshot();
        if (!data.hasUUID("Owner")) return DefaultPlayerSkin.get(entity.getUUID());
        var connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(data.getUUID("Owner"));
        return info == null ? DefaultPlayerSkin.get(data.getUUID("Owner")) : info.getSkin();
    }

    @Override
    public ResourceLocation getTextureLocation(FlameMirageAfterimageEntity entity) {
        return skin(entity).texture();
    }

    @Override
    public void render(FlameMirageAfterimageEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int light) {
        CompoundTag data = entity.snapshot();
        if (!data.hasUUID("Owner")) return;
        float remaining = 1.0F - (entity.tickCount + partialTick) / FlameMirageAfterimageEntity.LIFETIME;
        if (remaining <= 0.0F) return;
        int alpha = (int)(170.0F * Mth.clamp(remaining, 0.0F, 1.0F));
        if (alpha < 4) return;
        PlayerSkin skin = skin(entity);
        boolean thin = skin.model() == PlayerSkin.Model.SLIM;
        PlayerModel<LivingEntity> model = thin ? slim : wide;
        (thin ? slimRoot : wideRoot).getAllParts().forEach(ModelPart::resetPose);
        model.young = false;
        model.setAllVisible(true);
        applySnapshot(model, data);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - data.getFloat("BodyYaw")));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, (alpha << 24) | 0xFF9944);
        pose.popPose();
    }

    private static void applySnapshot(PlayerModel<LivingEntity> model, CompoundTag data) {
        float phase = data.getFloat("Walk") * 0.6662F;
        float speed = Mth.clamp(data.getFloat("Speed"), 0.0F, 1.0F);
        model.head.yRot = Mth.wrapDegrees(data.getFloat("HeadYaw") - data.getFloat("BodyYaw")) * Mth.DEG_TO_RAD;
        model.head.xRot = data.getFloat("Pitch") * Mth.DEG_TO_RAD;
        model.rightArm.xRot = Mth.cos(phase + Mth.PI) * speed;
        model.leftArm.xRot = Mth.cos(phase) * speed;
        model.rightLeg.xRot = Mth.cos(phase) * 1.4F * speed;
        model.leftLeg.xRot = Mth.cos(phase + Mth.PI) * 1.4F * speed;
        float swing = Mth.clamp(data.getFloat("Swing"), 0.0F, 1.0F);
        ModelPart arm = data.getBoolean("LeftHand") ? model.leftArm : model.rightArm;
        arm.xRot -= Mth.sin(swing * Mth.PI) * 1.2F;
        if (data.getBoolean("Crouch")) {
            model.body.xRot = 0.5F;
            model.rightArm.xRot += 0.4F;
            model.leftArm.xRot += 0.4F;
            model.head.y += 4.2F;
            model.body.y += 3.2F;
            model.rightArm.y += 3.2F;
            model.leftArm.y += 3.2F;
            model.rightLeg.z += 4.0F;
            model.leftLeg.z += 4.0F;
        }
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }
}
