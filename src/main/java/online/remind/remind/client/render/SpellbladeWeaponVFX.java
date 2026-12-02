package online.remind.remind.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.ability.SpellbladeElement;

/** Vanilla player renderer integration. Epic Fight uses its separate patched layer. */
@EventBusSubscriber(modid = KingdomKeysReMind.MODID,
        bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SpellbladeWeaponVFX {
    private SpellbladeWeaponVFX() {}
    private static int lastTick = -1;
    private static int renderCalls = 0;

    @SubscribeEvent
    public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new SpellbladeLayer(renderer));
            }
        }
    }

    private static class SpellbladeLayer extends
            RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        private SpellbladeLayer(RenderLayerParent<AbstractClientPlayer,
                PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                           AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (player.isInvisible()) return;
            SpellbladeElement element = SpellbladeElement.resolve(PlayerData.get(player));
            if (element == SpellbladeElement.NONE) return;

            if (SpellbladeEpicFightState.isBattleMode()) {
                return;
            }

            boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
            ItemStack rightItem = rightHanded ? player.getMainHandItem() : player.getOffhandItem();
            ItemStack leftItem = rightHanded ? player.getOffhandItem() : player.getMainHandItem();
            InteractionHand rightHand = rightHanded ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            InteractionHand leftHand = rightHanded ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;

            // IMPORTANT: the original uploaded class called RIGHT twice.
            renderWeapon(poseStack, buffer, player, partialTick, HumanoidArm.RIGHT,
                    rightHand, rightItem, element, ageInTicks);
            renderWeapon(poseStack, buffer, player, partialTick, HumanoidArm.LEFT,
                    leftHand, leftItem, element, ageInTicks);
        }

        private void renderWeapon(PoseStack poseStack, MultiBufferSource buffer,
                                  AbstractClientPlayer player, float partialTick,
                                  HumanoidArm arm, InteractionHand hand, ItemStack item,
                                  SpellbladeElement element, float age) {
            if (item.isEmpty()) return;

            poseStack.pushPose();
            try {
                // Preserve existing, working vanilla third-person weapon alignment.
                getParentModel().translateToHand(arm, poseStack);
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                boolean left = arm == HumanoidArm.LEFT;
                poseStack.translate((left ? -1.0F : 1.0F) / 16.0F,
                        0.125F, -0.625F);

                SpellbladeVisuals.render(poseStack, buffer, player, partialTick,
                        hand, element, age);
            } finally {
                poseStack.popPose();
            }
        }
    }
}
