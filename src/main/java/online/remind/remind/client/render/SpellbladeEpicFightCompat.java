package online.remind.remind.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.ability.SpellbladeElement;
import org.joml.Vector3f;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.renderer.patched.entity.PPlayerRenderer;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;

/** Epic Fight bridge; only loaded/initialized when Epic Fight is present. */
public final class SpellbladeEpicFightCompat {
    private SpellbladeEpicFightCompat() {}
    private static boolean registered;
    private static int lastTick = -1;
    private static int renderCalls = 0;

    // This subscriber must load even when the optional renderer classes are absent.
    @EventBusSubscriber(modid = KingdomKeysReMind.MODID,
        bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ClientSetup {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            if (ModList.get().isLoaded("epicfight")) {
                event.enqueueWork(SpellbladeEpicFightCompat::register);
            }
        }
    }

    public static void register() {
        if (registered) return;
        registered = true;

        EpicFightClientEventHooks.Registry.MODIFY_PATCHED_ENTITY.registerEvent(event -> {
            if (event.get(EntityType.PLAYER) instanceof PPlayerRenderer renderer) {

                System.out.println(
                        "[Spellblade] Attaching layer to renderer: "
                                + System.identityHashCode(renderer)
                );

                renderer.addCustomLayer(new SpellbladeBattleLayer());
            }
        }, "kkremind:spellblade");
    }

    private static class SpellbladeBattleLayer extends PatchedLayer<
            AbstractClientPlayer,
            AbstractClientPlayerPatch<AbstractClientPlayer>,
            PlayerModel<AbstractClientPlayer>,
            RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>> {
        private static int debugTick = -1;
        private static int debugCalls = 0;

        @Override
        protected void renderLayer(AbstractClientPlayerPatch<AbstractClientPlayer> patch,
                                   AbstractClientPlayer player,
                                   RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> vanillaLayer,
                                   PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                   OpenMatrix4f[] poses, float bob, float yRot, float xRot,
                                   float partialTicks) {

            if (player != net.minecraft.client.Minecraft.getInstance().player) {
                return;
            }

            if (player.isInvisible()) return;
            SpellbladeElement element = SpellbladeElement.resolve(PlayerData.get(player));
            if (element == SpellbladeElement.NONE) return;

            float age = player.tickCount + partialTicks;
            renderWeapon(player, patch, InteractionHand.MAIN_HAND, poseStack, buffer, poses, partialTicks, age, element);
            renderWeapon(player, patch, InteractionHand.OFF_HAND, poseStack, buffer, poses, partialTicks, age, element);
        }

        private void renderWeapon(AbstractClientPlayer player,
                                  AbstractClientPlayerPatch<AbstractClientPlayer> patch,
                                  InteractionHand hand, PoseStack poseStack,
                                  MultiBufferSource buffer, OpenMatrix4f[] poses,
                                  float partialTicks, float age, SpellbladeElement element) {
            ItemStack item = hand == InteractionHand.MAIN_HAND
                    ? player.getMainHandItem() : player.getOffhandItem();
            if (item.isEmpty()) return;
            if (hand == InteractionHand.MAIN_HAND && !patch.isMainhandItemValid()) return;
            if (hand == InteractionHand.OFF_HAND && !patch.isOffhandItemValid()) return;

            poseStack.pushPose();
            try {
                // Preserve Epic Fight's known-working animated weapon correction.
                OpenMatrix4f weaponMatrix = RenderEngine.getInstance()
                        .getItemRenderer(item).getCorrectionMatrix(patch, hand, poses);
                MathUtils.mulStack(poseStack, weaponMatrix);


                SpellbladeVisuals.render(
                        poseStack, buffer, player,
                        partialTicks, hand, element, age
                );
            } finally {
                poseStack.popPose();
            }
        }
    }
}
