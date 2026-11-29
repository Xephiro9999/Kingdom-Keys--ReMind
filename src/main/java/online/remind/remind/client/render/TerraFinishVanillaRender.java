package online.remind.remind.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.finishcommands.TerraFinishSequenceHandler;
import online.remind.remind.integration.TerraFinishEfmBridge;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Render-only visual rotation for Terra's vanilla Finisher.
 * Does NOT rotate the player's camera or perform any combat logic.
 * Does NOT require Epic Fight.
 */
@EventBusSubscriber(
        modid = KingdomKeysReMind.MODID,
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.GAME
)
public final class TerraFinishVanillaRender {
    private TerraFinishVanillaRender() {}

    private static final Set<UUID> PUSHED = new HashSet<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPre(RenderPlayerEvent.Pre event) {
        MobEffectInstance lock = event.getEntity().getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (lock == null || lock.getAmplifier() != 1) return;
        // EFM uses its own skeletal Root rotations: do not apply a second spin.
        if (TerraFinishEfmBridge.isEpicFightCombatMode(event.getEntity())) return;

        float elapsed = TerraFinishSequenceHandler.VISUAL_LOCK_TICKS
                - lock.getDuration() + event.getPartialTick();
        float angle = spinAngle(elapsed);
        if (angle == 0.0F) return;

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        PUSHED.add(event.getEntity().getUUID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPost(RenderPlayerEvent.Post event) {
        if (PUSHED.remove(event.getEntity().getUUID())) {
            event.getPoseStack().popPose();
        }
    }

    private static float spinAngle(float elapsed) {
        float first = oneSpin(elapsed,
                TerraFinishSequenceHandler.FIRST_SPIN_BEGIN,
                TerraFinishSequenceHandler.FIRST_SPIN_END);
        if (first != 0.0F) return first;
        return oneSpin(elapsed,
                TerraFinishSequenceHandler.SECOND_SPIN_BEGIN,
                TerraFinishSequenceHandler.SECOND_SPIN_END);
    }

    private static float oneSpin(float elapsed, int begin, int end) {
        if (elapsed < begin || elapsed >= end) return 0.0F;
        // One full 360-degree visual spin, smooth between Minecraft ticks.
        return 360.0F * (elapsed - begin) / (end - begin);
    }
}
