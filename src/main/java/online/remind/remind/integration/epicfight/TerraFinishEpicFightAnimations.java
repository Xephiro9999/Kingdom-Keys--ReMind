package online.remind.remind.integration.epicfight;

import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.AnimationManager;

public final class TerraFinishEpicFightAnimations {
    private TerraFinishEpicFightAnimations() {}

    public enum Part { SPIN_ONE, SPIN_TWO, RISE, FALL, IMPACT }

    // Retain the existing mod event listener. The shared kkremind builder registers the clips.
    public static void registerAnimations(AnimationManager.AnimationRegistryEvent ignored) {}

    public static void play(ServerPlayer player, Part part) {
        // The original 320 motion continues through both spins, the rise and the dive.
        if (part == Part.IMPACT) BbsFinishAnimations.play(player, BbsFinishAnimations.landing);
        if (part == Part.SPIN_ONE) BbsFinishAnimations.play(player, BbsFinishAnimations.terra);
    }
}
