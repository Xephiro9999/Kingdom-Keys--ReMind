package online.remind.remind.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.effect.ModMobEffectsRM;

@EventBusSubscriber(
        modid = KingdomKeysReMind.MODID,
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.GAME
)
public final class StatusBarrierVisuals {
    private StatusBarrierVisuals() {}

    private static final ResourceLocation WHITE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    KingdomKeysReMind.MODID,
                    "textures/entity/status_barrier_white.png"
            );

    private static final RenderType BARRIER_RENDER_TYPE =
            RenderType.entityTranslucent(WHITE_TEXTURE);

    // Tweak these to adjust smoothness and translucency.
    private static final int SEGMENTS = 24;
    private static final int SHELL_BANDS = 12;
    private static final int PROTECT_BANDS = 10;
    private static final int SHELL_ALPHA = 30;   // 0 invisible, 255 opaque
    private static final int PROTECT_ALPHA = 55;
    // Shield extends ahead of the player (not around their feet).
    private static final float PROTECT_FORWARD_OFFSET = 0.68F;
    private static final float PROTECT_ARC_HALF_ANGLE = (float) Math.toRadians(70.0D);
    private static final double MAX_VIEW_DISTANCE_SQR = 48.0D * 48.0D;

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        float partialTick = event.getPartialTick()
                .getGameTimeDeltaPartialTick(false);
        Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vertices = null;

        for (Player player : mc.level.players()) {
            boolean hasShell = player.hasEffect(ModMobEffectsRM.SHELL);
            boolean hasProtect = player.hasEffect(ModMobEffectsRM.PROTECT);
            if (!hasShell && !hasProtect) continue;

            // Avoid putting a pink surface across the local player's view.
            // Third-person still shows their own barrier.
            if (player == mc.player && mc.options.getCameraType().isFirstPerson()) {
                continue;
            }

            if (player.distanceToSqr(mc.player) > MAX_VIEW_DISTANCE_SQR) {
                continue;
            }

            if (vertices == null) {
                vertices = buffers.getBuffer(BARRIER_RENDER_TYPE);
            }

            double x = Mth.lerp(partialTick, player.xOld, player.getX());
            double y = Mth.lerp(partialTick, player.yOld, player.getY());
            double z = Mth.lerp(partialTick, player.zOld, player.getZ());
            float height = player.getBbHeight();
            float width = player.getBbWidth();
            float age = player.tickCount + partialTick;

            poseStack.pushPose();
            poseStack.translate(x - camera.x, y - camera.y, z - camera.z);

            // Full pink bubble, around the entire player.
            if (hasShell) {
                poseStack.pushPose();
                poseStack.translate(0.0D, height * 0.50D, 0.0D);
                float pulse = 1.0F + 0.018F * (float) Math.sin(age * 0.14F);
                float horizontalRadius = Math.max(0.96F, width * 1.5F) * pulse;
                float verticalRadius = (height * 0.57F + 0.14F) * pulse;
                drawSurface(vertices, poseStack.last(), horizontalRadius,
                        verticalRadius, SHELL_BANDS, -Mth.HALF_PI,
                        Mth.HALF_PI, 255, 115, 202, SHELL_ALPHA);
                poseStack.popPose();
            }

            // Protect: a curved, upright SHIELD IN FRONT of the player.
            // Viewed from the side:  player o  ) shield
            // It tracks facing yaw, not an EFM bone/root animation.
            if (hasProtect) {
                poseStack.pushPose();
                float yaw = Mth.rotLerp(partialTick, player.yRotO, player.getYRot());
                // Local +Z is forward at yaw=0 (Minecraft faces +Z).
                poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
                poseStack.translate(0.0D, height * 0.52D,
                        PROTECT_FORWARD_OFFSET);

                float pulse = 1.0F + 0.012F * (float) Math.sin(age * 0.12F);
                float halfWidth = Math.max(1.05F, width * 1.6F) * pulse;
                float halfHeight = height * 0.59F * pulse;
                float bulgeDepth = 0.48F * pulse;

                drawForwardShield(vertices, poseStack.last(),
                        halfWidth, halfHeight, bulgeDepth,
                        64, 210, 220, PROTECT_ALPHA);
                poseStack.popPose();
            }

            poseStack.popPose();
        }

        // Flush just our translucent texture. Other client renderers are untouched.
        if (vertices != null) {
            buffers.endBatch(BARRIER_RENDER_TYPE);
        }
    }

    /** Draw quad strips over a spherical latitude range, with outward normals. */
    private static void drawSurface(
            VertexConsumer vertices,
            PoseStack.Pose pose,
            float horizontalRadius,
            float verticalRadius,
            int bands,
            float minLatitude,
            float maxLatitude,
            int red, int green, int blue, int alpha
    ) {
        for (int band = 0; band < bands; band++) {
            float t0 = (float) band / bands;
            float t1 = (float) (band + 1) / bands;
            float lat0 = Mth.lerp(t0, minLatitude, maxLatitude);
            float lat1 = Mth.lerp(t1, minLatitude, maxLatitude);

            for (int segment = 0; segment < SEGMENTS; segment++) {
                float u0 = (float) segment / SEGMENTS;
                float u1 = (float) (segment + 1) / SEGMENTS;
                float lon0 = u0 * Mth.TWO_PI;
                float lon1 = u1 * Mth.TWO_PI;

                // Winding gives outward-facing triangles for a viewer outside.
                addVertex(vertices, pose, horizontalRadius, verticalRadius,
                        lat0, lon0, u0, t0, red, green, blue, alpha);
                addVertex(vertices, pose, horizontalRadius, verticalRadius,
                        lat1, lon0, u0, t1, red, green, blue, alpha);
                addVertex(vertices, pose, horizontalRadius, verticalRadius,
                        lat1, lon1, u1, t1, red, green, blue, alpha);
                addVertex(vertices, pose, horizontalRadius, verticalRadius,
                        lat0, lon1, u1, t0, red, green, blue, alpha);
            }
        }
    }

    /**
     * Upright curved shield, ahead of the player, opening backwards.
     *
     * It is a partial ellipsoid cap: horizontal sweep +/- 70 degrees
     * and vertical sweep from feet to above the head. The middle
     * bulges forward, while the edges curl back toward the player.
     * Geometry is in local coordinates, rotated by the player's yaw.
     */
    private static void drawForwardShield(
            VertexConsumer vertices,
            PoseStack.Pose pose,
            float halfWidth,
            float halfHeight,
            float bulgeDepth,
            int red, int green, int blue, int alpha
    ) {
        for (int band = 0; band < PROTECT_BANDS; band++) {
            float v0 = (float) band / PROTECT_BANDS;
            float v1 = (float) (band + 1) / PROTECT_BANDS;
            float lat0 = Mth.lerp(v0, -Mth.HALF_PI, Mth.HALF_PI);
            float lat1 = Mth.lerp(v1, -Mth.HALF_PI, Mth.HALF_PI);

            for (int segment = 0; segment < SEGMENTS; segment++) {
                float u0 = (float) segment / SEGMENTS;
                float u1 = (float) (segment + 1) / SEGMENTS;
                float angle0 = Mth.lerp(u0, -PROTECT_ARC_HALF_ANGLE,
                        PROTECT_ARC_HALF_ANGLE);
                float angle1 = Mth.lerp(u1, -PROTECT_ARC_HALF_ANGLE,
                        PROTECT_ARC_HALF_ANGLE);

                // This winding faces forward (positive local Z).
                shieldVertex(vertices, pose, halfWidth, halfHeight, bulgeDepth,
                        lat0, angle0, u0, v0, red, green, blue, alpha);
                shieldVertex(vertices, pose, halfWidth, halfHeight, bulgeDepth,
                        lat0, angle1, u1, v0, red, green, blue, alpha);
                shieldVertex(vertices, pose, halfWidth, halfHeight, bulgeDepth,
                        lat1, angle1, u1, v1, red, green, blue, alpha);
                shieldVertex(vertices, pose, halfWidth, halfHeight, bulgeDepth,
                        lat1, angle0, u0, v1, red, green, blue, alpha);
            }
        }
    }

    private static void shieldVertex(
            VertexConsumer vertices, PoseStack.Pose pose,
            float halfWidth, float halfHeight, float bulgeDepth,
            float latitude, float angle, float u, float v,
            int red, int green, int blue, int alpha
    ) {
        float cosLat = Mth.cos(latitude);
        float sinLat = Mth.sin(latitude);
        float sinAngle = Mth.sin(angle);
        float cosAngle = Mth.cos(angle);

        float x = halfWidth * cosLat * sinAngle;
        float y = halfHeight * sinLat;
        float z = bulgeDepth * cosLat * cosAngle;

        // Ellipsoid normal: derivative of ellipsoid implicit equation.
        float nx = cosLat * sinAngle / halfWidth;
        float ny = sinLat / halfHeight;
        float nz = cosLat * cosAngle / bulgeDepth;
        float invLength = 1.0F / (float) Math.sqrt(nx * nx + ny * ny + nz * nz);

        vertices.addVertex(pose, x, y, z)
                .setColor(red, green, blue, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, nx * invLength, ny * invLength, nz * invLength);
    }

    private static void addVertex(
            VertexConsumer vertices,
            PoseStack.Pose pose,
            float horizontalRadius,
            float verticalRadius,
            float latitude,
            float longitude,
            float u, float v,
            int red, int green, int blue, int alpha
    ) {
        float cosLat = Mth.cos(latitude);
        float nx = cosLat * Mth.cos(longitude);
        float ny = Mth.sin(latitude);
        float nz = cosLat * Mth.sin(longitude);

        vertices.addVertex(
                        pose,
                        horizontalRadius * nx,
                        verticalRadius * ny,
                        horizontalRadius * nz
                )
                .setColor(red, green, blue, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0) // Full bright: soft magic glow in low light.
                .setNormal(pose, nx, ny, nz);
    }
}
