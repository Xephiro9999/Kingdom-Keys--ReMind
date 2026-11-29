package online.remind.remind.integration.epicfight;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import online.kingdomkeys.kingdomkeys.integration.epicfight.init.KKAnimations;
import online.remind.remind.KingdomKeysReMind;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Reuse existing Kingdom Keys x EFM casting animations instead of custom JSON.
 * Both are ActionAnimation poses, not attack collider animations.
 */
public final class AquaFinishEpicFightAnimations {
    private AquaFinishEpicFightAnimations() {}
    private static final boolean DEBUG = false;

    public static void play(ServerPlayer player, int phase) {
        if (player == null || !KingdomKeysReMind.efmLoaded) return;
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(
                player, ServerPlayerPatch.class);
        if (patch == null || !patch.isEpicFightMode()) return;

        AnimationAccessor<? extends StaticAnimation> animation = switch (phase) {
            case 0 -> KKAnimations.INDIRECT_CAST;
            case 1 -> KKAnimations.PROJECTILE_CAST;
            default -> null;
        };
        if (animation == null) return;
        patch.playAnimationSynchronized(animation, 0.0F);
        if (DEBUG) player.sendSystemMessage(Component.literal(
                "[Aqua EFM] Requested " + (phase == 0 ? "CAST" : "RELEASE")
                        + " -> " + animation.registryName()));
    }
}
