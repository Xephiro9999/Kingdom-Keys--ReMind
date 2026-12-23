package online.remind.remind.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import online.kingdomkeys.kingdomkeys.client.TrailRenderer;
import online.remind.remind.ability.SpellbladeElement;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Shared weapon-local Spellblade visuals for vanilla and Epic Fight render paths.
 * Call only AFTER applying the selected weapon's hand/attachment transform.
 */
public final class SpellbladeVisuals {
    private SpellbladeVisuals() {}

    // Match the existing working Keyblade alignment.
    private static final int SEGMENTS = 48;
    private static final double LENGTH = 2.2D;
    private static final double RADIUS = 0.18D;
    private static final double BLADE_START = 0.15D;
    private static final double BLADE_DIRECTION = 1.0D;
    private static final double TURNS = 5.0D;
    private static final double SWIRL_SPEED = 0.16D;
    private static final double PULSE_SPEED = 0.22D;
    private static final double PULSE_STRENGTH = 0.20D;
    private static final double BREATH_STRENGTH = 0.10D;
    private static final float TRAIL_WIDTH = 0.022F;
    private static final int MOTES_PER_STRAND = 4;
    private static final double MOTE_SPEED = 0.018D;
    private static final double MOTE_LENGTH = 0.025D;
    private static final float MOTE_WIDTH = 0.055F;
    private static final int PARTICLE_INTERVAL = 2;

    // Tick guard: do not spawn particles on every render frame.
    // Index 0 = main hand, 1 = offhand, independent of the dominant arm.
    private static final Map<UUID, int[]> LAST_PARTICLE_TICK = new HashMap<>();
    private static net.minecraft.client.multiplayer.ClientLevel lastParticleLevel;

    private record Style(double phase, float red, float green, float blue, ParticleOptions particle) {}

    private static final Style FIRE_STYLE = new Style(
            0.0D, 1.0F, 0.15F, 0.04F, ParticleTypes.SMALL_FLAME);
    private static final Style BLIZZARD_STYLE = new Style(
            Math.PI * 0.5D, 0.1F, 0.85F, 1.0F, ParticleTypes.SNOWFLAKE);
    private static final Style THUNDER_STYLE = new Style(
            Math.PI, 1.0F, 0.9F, 0.08F, ParticleTypes.ELECTRIC_SPARK);
    private static final Style WATER_STYLE = new Style(
            Math.PI * 1.5D, 0.1F, 0.4F, 1.0F, ParticleTypes.BUBBLE_POP);
    private static final Style LIGHT_STYLE = new Style(
            Math.PI * 0.25D, 1.0F, 0.94F, 0.65F, ParticleTypes.END_ROD);
    private static final Style DARK_STYLE = new Style(
            Math.PI * 1.25D, 0.22F, 0.13F, 0.31F, new DustParticleOptions( new Vector3f(0.06F, 0.04F, 0.08F), 1.0F ));

    private static Style styleFor(SpellbladeElement element) {
        return switch (element) {
            case FIRE -> FIRE_STYLE;
            case BLIZZARD -> BLIZZARD_STYLE;
            case THUNDER -> THUNDER_STYLE;
            case WATER -> WATER_STYLE;
            case LIGHT -> LIGHT_STYLE;
            case DARK -> DARK_STYLE;
            default -> null;
        };
    }

    public static void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            AbstractClientPlayer player,
            float partialTick,
            InteractionHand hand,
            SpellbladeElement element,
            float age
    ) {
        Style style = styleFor(element);
        if (style == null) {
            return;
        }

        drawSpiralsAndMotes(poseStack, buffer, age, style.phase(), style.red(), style.green(), style.blue(), element);
        if (shouldSpawnParticles(player, hand)) {
            spawnElementalParticle(poseStack, player, partialTick, hand, age, style.phase(), style.particle());
        }
    }

    private static boolean shouldSpawnParticles(AbstractClientPlayer player, InteractionHand hand) {
        // Clear per-world tick guards when reconnecting or switching worlds.
        if (lastParticleLevel != player.level()) {
            LAST_PARTICLE_TICK.clear();
            lastParticleLevel = (net.minecraft.client.multiplayer.ClientLevel) player.level();
        }
        if (player.tickCount % PARTICLE_INTERVAL != 0) return false;
        int[] last = LAST_PARTICLE_TICK.computeIfAbsent(player.getUUID(),
                ignored -> new int[]{Integer.MIN_VALUE, Integer.MIN_VALUE});
        int slot = hand == InteractionHand.MAIN_HAND ? 0 : 1;
        if (last[slot] == player.tickCount) return false;
        last[slot] = player.tickCount;
        return true;
    }

    private static Vec3 getSpiralPoint(double progress, float age, double phase, int strand) {
        double direction = strand == 0 ? 1.0D : -1.0D;
        double angle = progress * TURNS * Math.PI * 2.0D * direction
                + age * SWIRL_SPEED * direction + phase + strand * Math.PI;
        double taper = 0.35D + 0.65D * Math.sin(progress * Math.PI);
        double breathing = 1.0D + Math.sin(age * 0.12D + phase
                + progress * Math.PI * 2.0D) * BREATH_STRENGTH;
        double pulse = 1.0D + Math.sin(progress * Math.PI * 4.0D
                - age * PULSE_SPEED + phase) * PULSE_STRENGTH;
        double r = RADIUS * taper * breathing * pulse;
        double y = BLADE_DIRECTION * (BLADE_START + progress * LENGTH);
        return new Vec3(Math.cos(angle) * r, y, Math.sin(angle) * r);
    }

    private static void drawSpiralsAndMotes(PoseStack poseStack, MultiBufferSource buffer,
                                            float age, double phase, float red, float green,
                                            float blue, SpellbladeElement element) {
        var vertices = buffer.getBuffer(RenderType.debugQuads());
        for (int strand = 0; strand < 2; strand++) {
            Vec3[] points = new Vec3[SEGMENTS + 1];
            for (int i = 0; i <= SEGMENTS; i++) {
                points[i] = getSpiralPoint((double) i / SEGMENTS, age, phase, strand);
            }
            TrailRenderer.render(points, Vec3.ZERO, poseStack.last().pose(), vertices,
                    red, green, blue, strand == 0 ? TRAIL_WIDTH : TRAIL_WIDTH * 0.65F);

            for (int mote = 0; mote < MOTES_PER_STRAND; mote++) {
                double progress = (age * MOTE_SPEED + (double) mote / MOTES_PER_STRAND
                        + strand * 0.125D + phase / (Math.PI * 2.0D)) % 1.0D;
                if (progress < 0) progress += 1.0D;
                double fade = Math.min(1.0D, Math.min(progress, 1.0D - progress) * 12.0D);
                if (fade <= 0.05D) continue;

                // Kingdom Keys TrailRenderer requires at least four points;
                // three points produce no quads in its internal draw loop.
                Vec3[] motePoints = new Vec3[5];
                for (int k = 0; k < motePoints.length; k++) {
                    double offset = ((double) k / (motePoints.length - 1) * 2.0D - 1.0D)
                            * MOTE_LENGTH;
                    double pos = Math.max(0.0D, Math.min(1.0D, progress + offset));
                    motePoints[k] = getSpiralPoint(pos, age, phase, strand);
                }

                // Dark motes stay muted; the previous white mix made them lavender.
                float moteRed = element == SpellbladeElement.DARK ? 0.36F : red * 0.55F + 0.45F;
                float moteGreen = element == SpellbladeElement.DARK ? 0.24F : green * 0.55F + 0.45F;
                float moteBlue = element == SpellbladeElement.DARK ? 0.46F : blue * 0.55F + 0.45F;
                TrailRenderer.render(motePoints, Vec3.ZERO, poseStack.last().pose(), vertices,
                        moteRed, moteGreen, moteBlue, (float) (MOTE_WIDTH * fade));
            }
        }
    }

    private static void spawnElementalParticle(PoseStack poseStack, AbstractClientPlayer player,
                                               float partialTick, InteractionHand hand, float age,
                                               double phase, ParticleOptions particle) {
        int strand = (player.tickCount / PARTICLE_INTERVAL
                + (hand == InteractionHand.OFF_HAND ? 1 : 0)) & 1;
        double progress = (age * MOTE_SPEED
                + (hand == InteractionHand.OFF_HAND ? 0.3D : 0.0D)) % 1.0D;
        if (progress < 0.0D) progress += 1.0D;
        Vec3 point = getSpiralPoint(progress, age, phase, strand);
        Vector3f relative = poseStack.last().pose().transformPosition(
                new Vector3f((float) point.x, (float) point.y, (float) point.z));

        // Render-layer pose matrices are entity-relative. Translate to world position.
        // Rendering coordinates are relative to the camera.
        // Convert them back to world coordinates.
        Vec3 cameraPos = Minecraft.getInstance()
                .gameRenderer.getMainCamera().getPosition();

        double worldX = cameraPos.x + relative.x();
        double worldY = cameraPos.y + relative.y();
        double worldZ = cameraPos.z + relative.z();

        double vx = player.getRandom().nextGaussian() * 0.015D;
        double vy = 0.015D + player.getRandom().nextDouble() * 0.015D;
        double vz = player.getRandom().nextGaussian() * 0.015D;

        player.level().addParticle(
                particle,
                worldX,
                worldY,
                worldZ,
                vx,
                vy,
                vz
        );
    }
}
