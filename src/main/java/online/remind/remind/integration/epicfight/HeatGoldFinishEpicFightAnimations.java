package online.remind.remind.integration.epicfight;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** Existing EFM actions only; scripted damage belongs to the finish handler. */
public final class HeatGoldFinishEpicFightAnimations {
    private HeatGoldFinishEpicFightAnimations() {}
    private static final boolean DEBUG = false; // temporary diagnostic output

    public static void playHeatSlash(ServerPlayer player, int phase) {
        play(player, switch (phase) {
            case 0 -> Animations.SWORD_AUTO3;
            case 1 -> Animations.UCHIGATANA_AUTO3;
            default -> null;
        }, "HEAT_SLASH_" + phase);
    }

    public static void playGoldRush(ServerPlayer player) {
        play(player, Animations.GREATSWORD_AIR_SLASH, "GOLD_RUSH");
    }

    private static void play(ServerPlayer player,
                             AnimationAccessor<? extends StaticAnimation> animation, String label) {
        if (player == null || animation == null) return;
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(
                player, ServerPlayerPatch.class);
        if (patch == null) {
            if (DEBUG) player.sendSystemMessage(Component.literal(
                    "[Heat/Gold EFM] " + label + " FAILED: no ServerPlayerPatch"));
            return;
        }
        if (!patch.isEpicFightMode()) {
            if (DEBUG) player.sendSystemMessage(Component.literal(
                    "[Heat/Gold EFM] " + label + " FAILED: not in EFM combat mode"));
            return;
        }
        patch.playAnimationSynchronized(animation, 0.0F);
        if (DEBUG) player.sendSystemMessage(Component.literal(
                "[Heat/Gold EFM] REQUESTED " + label + " -> " + animation.registryName()));
    }
}
