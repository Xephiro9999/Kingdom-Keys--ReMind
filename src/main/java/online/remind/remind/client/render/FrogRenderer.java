package online.remind.remind.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.FrogVariant;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.handler.FrogHandler;

import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID, value = Dist.CLIENT)
public final class FrogRenderer {
    // Render-only entities. Never add them to the world or run their AI.
    private static final Map<LivingEntity, Frog> FROGS = new WeakHashMap<>();

    private FrogRenderer() {}

    private static Frog standIn(LivingEntity entity) {
        return FROGS.computeIfAbsent(entity, original -> {
            Frog frog = new Frog(EntityType.FROG, original.level());
            frog.setNoAi(true);
            // Vanilla cold variant is green.
            frog.setVariant(original.level().registryAccess()
                    .registryOrThrow(Registries.FROG_VARIANT)
                    .getHolderOrThrow(FrogVariant.COLD));
            frog.tickCount = original.tickCount;
            return frog;
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!FrogHandler.isFrog(player)) return;
        event.setCanceled(true);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        try {
            if (player instanceof AbstractClientPlayer clientPlayer) {
                Vec3 offset = event.getRenderer().getRenderOffset(clientPlayer, event.getPartialTick());
                pose.translate(-offset.x, -offset.y, -offset.z);
            }
            renderFrog(player, event.getPartialTick(), pose,
                    event.getMultiBufferSource(), event.getPackedLight());
        } finally {
            pose.popPose();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderMob(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        // Players use the separate hook. Stand-in frogs have no Frog effect.
        if (entity instanceof Player || !FrogHandler.isFrog(entity)) return;
        event.setCanceled(true);
        renderFrog(entity, event.getPartialTick(), event.getPoseStack(),
                event.getMultiBufferSource(), event.getPackedLight());
    }

    private static void renderFrog(LivingEntity entity, float partial, PoseStack pose,
                                   MultiBufferSource buffers, int light) {
        Frog frog = standIn(entity);
        frog.setPos(entity.getX(), entity.getY(), entity.getZ());
        frog.xo = entity.xo;
        frog.yo = entity.yo;
        frog.zo = entity.zo;
        frog.yBodyRot = entity.yBodyRot;
        frog.yBodyRotO = entity.yBodyRotO;
        frog.yHeadRot = entity.yHeadRot;
        frog.yHeadRotO = entity.yHeadRotO;
        frog.setYRot(entity.getYRot());
        frog.yRotO = entity.yRotO;
        frog.setXRot(entity.getXRot());
        frog.xRotO = entity.xRotO;
        frog.tickCount = entity.tickCount;
        frog.hurtTime = entity.hurtTime;
        frog.hurtDuration = entity.hurtDuration;
        frog.setInvisible(entity.isInvisible());
        pose.pushPose();
        try {
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(frog)
                    .render(frog, entity.getViewYRot(partial), partial, pose, buffers, light);
        } finally {
            pose.popPose();
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            FROGS.clear();
            return;
        }
        FROGS.entrySet().removeIf(entry -> {
            LivingEntity entity = entry.getKey();
            return entity == null || entity.isRemoved() || entity.level() != mc.level
                    || !FrogHandler.isFrog(entity);
        });
        FROGS.forEach((entity, frog) -> {
            frog.tickCount = entity.tickCount;
            double dx = entity.getX() - entity.xo;
            double dz = entity.getZ() - entity.zo;
            frog.walkAnimation.update(Math.min((float)Math.sqrt(dx * dx + dz * dz) * 4F, 1F), 0.4F);
            frog.jumpAnimationState.animateWhen(!entity.onGround() && !entity.isInWater(), frog.tickCount);
            frog.swimIdleAnimationState.animateWhen(entity.isInWater(), frog.tickCount);
        });
    }

    @SubscribeEvent
    public static void renderHand(RenderHandEvent event) {
        if (FrogHandler.isFrog(Minecraft.getInstance().player)) event.setCanceled(true);
    }
}
