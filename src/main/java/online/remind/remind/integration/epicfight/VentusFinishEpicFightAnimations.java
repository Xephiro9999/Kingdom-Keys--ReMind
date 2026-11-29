package online.remind.remind.integration.epicfight;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import online.remind.remind.KingdomKeysReMind;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** Stock EFM visual motions; VentusFinishSequenceHandler owns ALL damage. */
public final class VentusFinishEpicFightAnimations {
    private VentusFinishEpicFightAnimations() {}
    private static final boolean DEBUG = false;

    public static void play(ServerPlayer player, int hitIndex) {
        if (player == null || !KingdomKeysReMind.efmLoaded) return;
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(
                player, ServerPlayerPatch.class);
        if (patch == null || !patch.isEpicFightMode()) return;

        AnimationAccessor<? extends StaticAnimation> animation = switch (hitIndex) {
            case 0 -> Animations.SWORD_AUTO1;
            case 1 -> Animations.SWORD_AUTO2;
            case 2 -> Animations.SWORD_AUTO3;
            case 3 -> Animations.LONGSWORD_AUTO3;
            default -> null;
        };
        if (animation == null) return;

        patch.playAnimationSynchronized(animation, 0.0F);
        if (DEBUG) player.sendSystemMessage(Component.literal(
                "[Ventus EFM] Requested phase " + (hitIndex + 1)
                        + " -> " + animation.registryName()));
    }
}
