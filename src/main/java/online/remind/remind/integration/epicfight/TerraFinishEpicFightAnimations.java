package online.remind.remind.integration.epicfight;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import online.remind.remind.KingdomKeysReMind;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;


public final class TerraFinishEpicFightAnimations {
    private TerraFinishEpicFightAnimations() {}

    public enum Part { SPIN_ONE, SPIN_TWO, RISE, FALL, IMPACT }


    public static void registerAnimations(AnimationManager.AnimationRegistryEvent ignored) {
        // Intentionally empty.
    }

    public static void play(ServerPlayer player, Part part) {
        if (player == null || !KingdomKeysReMind.efmLoaded) return;

        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(
                player, ServerPlayerPatch.class);
        if (patch == null || !patch.isEpicFightMode()) return;

        // The 2 spin phases are short; a stock whirlwind is interrupted by
        // the next phase. This is a placeholder for the eventual custom motion.
        AnimationAccessor<? extends StaticAnimation> animation = switch (part) {
            case SPIN_ONE -> Animations.STEEL_WHIRLWIND;
            case SPIN_TWO -> Animations.STEEL_WHIRLWIND;
            case RISE -> Animations.LONGSWORD_AUTO3;
            case FALL -> Animations.GREATSWORD_AIR_SLASH;
            // Short 0.6s animation: ends before the clean-V3 recovery guard.
            case IMPACT -> Animations.SWORD_AUTO3;
        };

        if (animation == null) {
            KingdomKeysReMind.LOGGER.warn("Missing stock Epic Fight animation for Terra: {}", part);
            return;
        }

        // Diagnostic: confirms the server actually requested the clip.
        // It does not claim the client rendered it successfully.
        patch.playAnimationSynchronized(animation, 0.0F);
    }
}
