package online.remind.remind.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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

import org.joml.Vector3f;

@EventBusSubscriber(
        modid = KingdomKeysReMind.MODID,
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.GAME
)
public final class StatusBarrierVisuals {
    private StatusBarrierVisuals() {}

    private static final ResourceLocation SHELL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    KingdomKeysReMind.MODID,
                    "textures/entity/status_shell.png"
            );

    private static final RenderType SHELL_RENDER_TYPE =
            RenderType.entityTranslucent(SHELL_TEXTURE);

    // Tweak these to adjust smoothness and translucency.
    private static final int SEGMENTS = 24;
    private static final int SHELL_BANDS = 12;
    private static final int SHELL_ALPHA = 110;   // 0 invisible, 255 opaque
    private static final int PROTECT_ALPHA = 90;

    private static final int BARRIER_CENTER_ALPHA = 3;
    private static final float BARRIER_EDGE_POWER = 2.0F;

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
                vertices = buffers.getBuffer(SHELL_RENDER_TYPE);
            }

            double x = Mth.lerp(partialTick, player.xOld, player.getX());
            double y = Mth.lerp(partialTick, player.yOld, player.getY());
            double z = Mth.lerp(partialTick, player.zOld, player.getZ());
            float height = player.getBbHeight();
            float width = player.getBbWidth();
            float age = player.tickCount + partialTick;

            poseStack.pushPose();
            poseStack.translate(x - camera.x, y - camera.y, z - camera.z);

            poseStack.translate(0.0D, height * 0.50D, 0.0D);
            if (hasShell) {
                drawBarrier(vertices, poseStack.last(), width, height, age, 0.14F, 255, 115, 202, SHELL_ALPHA);
            }
            if (hasProtect) {
                drawBarrier(vertices, poseStack.last(), width, height, age, 0.12F, 64, 210, 220, PROTECT_ALPHA);
            }
            poseStack.popPose();
        }

        if (vertices != null) {
            buffers.endBatch(SHELL_RENDER_TYPE);
        }
    }

    private static void drawBarrier(
            VertexConsumer vertices, PoseStack.Pose pose, float width, float height, float age,
            float speed, int red, int green, int blue, int alpha
    ) {
        float pulse = 1.0F + 0.018F * (float) Math.sin(age * speed);
        float horizontal = Math.max(0.96F, width * 1.5F) * pulse;
        float vertical = (height * 0.57F + 0.14F) * pulse;
        drawSurface(vertices, pose, horizontal, vertical, SHELL_BANDS, -Mth.HALF_PI,
                Mth.HALF_PI, red, green, blue, alpha);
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

                // Calculate the center of this surface quad.
                float midLat = (lat0 + lat1) * 0.5F;
                float midLon = (lon0 + lon1) * 0.5F;

                float cosLat = Mth.cos(midLat);

                float nx = cosLat * Mth.cos(midLon);
                float ny = Mth.sin(midLat);
                float nz = cosLat * Mth.sin(midLon);

                float x = horizontalRadius * nx;
                float y = verticalRadius * ny;
                float z = horizontalRadius * nz;

// Don't draw the front-facing portion of Shell.
                if (isFacingCamera(
                        pose,
                        x, y, z,
                        nx / horizontalRadius,
                        ny / verticalRadius,
                        nz / horizontalRadius
                )) {
                    continue;
                }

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

    private static boolean isFacingCamera(
            PoseStack.Pose pose,
            float x, float y, float z,
            float nx, float ny, float nz
    ) {
        Vector3f position = pose.pose().transformPosition(
                x, y, z, new Vector3f()
        );

        Vector3f normal = pose.pose().transformDirection(
                nx, ny, nz, new Vector3f()
        ).normalize();

        Vector3f toCamera = position.negate();

        if (toCamera.lengthSquared() < 0.000001F) {
            return false;
        }

        toCamera.normalize();

        return normal.dot(toCamera) > 0.0F;
    }

    private static int calculateEdgeAlpha(
            PoseStack.Pose pose,
            float x, float y, float z,
            float nx, float ny, float nz,
            int maxAlpha
    ) {
        Vector3f position = pose.pose().transformPosition(
                x, y, z, new Vector3f()
        );

        Vector3f normal = pose.pose().transformDirection(
                nx, ny, nz, new Vector3f()
        ).normalize();

        Vector3f viewDirection = new Vector3f(position).negate();

        if (viewDirection.lengthSquared() < 0.000001F) {
            return 0;
        }

        viewDirection.normalize();

        // Positive = front-facing surface.
        float facing = normal.dot(viewDirection);

        // Stronger transparency toward the center.
        float edge = 1.0F - Math.abs(facing);
        edge = Mth.clamp(edge, 0.0F, 1.0F);

        float fresnel = (float) Math.pow(edge, 1.5F);

        // Back surfaces remain visible.
        // Front surfaces are much more transparent.
        int surfaceAlpha = facing > 0.0F
                ? 4
                : Math.round(maxAlpha * 0.65F);

        int rimAlpha = Math.round(maxAlpha * fresnel);

        return Mth.clamp(
                Math.max(surfaceAlpha, rimAlpha),
                0,
                255
        );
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

        float x = horizontalRadius * nx;
        float y = verticalRadius * ny;
        float z = horizontalRadius * nz;

// Calculate view-dependent opacity.
        int edgeAlpha = calculateEdgeAlpha(
                pose,
                x, y, z,
                nx / horizontalRadius,
                ny / verticalRadius,
                nz / horizontalRadius,
                alpha
        );

        vertices.addVertex(pose, x, y, z)
                .setColor(red, green, blue, edgeAlpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, nx, ny, nz);
    }
}
