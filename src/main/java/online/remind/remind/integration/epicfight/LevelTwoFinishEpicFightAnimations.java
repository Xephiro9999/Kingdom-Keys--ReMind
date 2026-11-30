package online.remind.remind.integration.epicfight;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import online.kingdomkeys.kingdomkeys.integration.epicfight.init.KKAnimations;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordGetter;
import online.remind.remind.effect.ModMobEffectsRM;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Uses only existing Epic Fight and Kingdom Keys animations.
 * No custom JSON registration and NO damage from this class.
 */
public final class LevelTwoFinishEpicFightAnimations {
    private LevelTwoFinishEpicFightAnimations() {}
    private static final boolean DEBUG = false;
    private static final int AIR_FLAIR_LOCK_AMPLIFIER = 5;
    private static final float AIR_FLAIR_SPEED = 2.4F;
    private static boolean stationaryOverrideInstalled = false;

    /**
     * Only while the Air Flair lock (amplifier 5) is active:
     *  - increase Steel Whirlwind's playback speed;
     *  - return zero movement coordinates, leaving its skeletal spin visible.
     * Other users of Steel Whirlwind retain their original properties.
     * This must run separately on both logical server and physical client.
     */
    public static void prepareStationaryAirFlair() {
        if (stationaryOverrideInstalled || Animations.STEEL_WHIRLWIND == null) return;
        StaticAnimation spin = Animations.STEEL_WHIRLWIND.get();
        if (spin == null) return;

        PlaybackSpeedModifier originalSpeed = spin.getProperty(
                StaticAnimationProperty.PLAY_SPEED_MODIFIER).orElse(null);
        MoveCoordGetter originalMovement = spin.getProperty(
                ActionAnimationProperty.COORD_GET).orElse(MoveCoordFunctions.MODEL_COORD);

        spin.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER,
                (animation, patch, speed, previousTime, currentTime) -> {
                    if (isAirFlairCaster(patch.getOriginal())) return AIR_FLAIR_SPEED;
                    return originalSpeed == null ? speed
                            : originalSpeed.modify(animation, patch, speed, previousTime, currentTime);
                });
        spin.addProperty(ActionAnimationProperty.COORD_GET,
                (animation, patch, sheet, previousTime, currentTime) -> {
                    if (isAirFlairCaster(patch.getOriginal())) return new Vec3f(0.0F, 0.0F, 0.0F);
                    return originalMovement.get(animation, patch, sheet, previousTime, currentTime);
                });
        stationaryOverrideInstalled = true;
    }

    private static boolean isAirFlairCaster(LivingEntity entity) {
        MobEffectInstance lock = entity.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        return lock != null && lock.getAmplifier() == AIR_FLAIR_LOCK_AMPLIFIER;
    }

    public static void playRisingRock(ServerPlayer player, int phase) {
        AnimationAccessor<? extends StaticAnimation> selected = switch (phase) {
            case 0 -> Animations.SWORD_AUTO1;
            case 1 -> Animations.SWORD_AUTO2;
            case 2 -> Animations.SWORD_AUTO3;
            case 3 -> Animations.GREATSWORD_AIR_SLASH;
            case 4 -> Animations.GREATSWORD_AUTO1;
            default -> null;
        };
        play(player, selected, "RISING_ROCK_" + phase);
    }

    public static void playAirFlair(ServerPlayer player) {
        // Install the same per-caster override on the logical server.
        prepareStationaryAirFlair();
        // One uninterrupted, sped-up stationary spin. Scripted hit windows
        // stay in LevelTwoFinishSequenceHandler, not EFM's attack collider.
        play(player, Animations.STEEL_WHIRLWIND, "AIR_FLAIR");
    }

    public static void playMagicPulse(ServerPlayer player, int phase) {
        // Kingdom Keys already supplies these two casting poses.
        play(player, phase == 0 ? KKAnimations.INDIRECT_CAST
                : phase == 1 ? KKAnimations.PROJECTILE_CAST : null,
                "MAGIC_PULSE_" + phase);
    }

    private static void play(ServerPlayer player,
                             AnimationAccessor<? extends StaticAnimation> animation,
                             String label) {
        if (player == null || animation == null) return;
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(
                player, ServerPlayerPatch.class);
        if (patch == null || !patch.isEpicFightMode()) return;

        patch.playAnimationSynchronized(animation, 0.0F);
        if (DEBUG) player.sendSystemMessage(Component.literal(
                "[Level 2 EFM] " + label + " -> " + animation.registryName()));
    }
}
