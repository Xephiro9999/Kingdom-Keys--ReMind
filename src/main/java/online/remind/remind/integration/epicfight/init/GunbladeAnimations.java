package online.remind.remind.integration.epicfight.init;

import online.remind.remind.KingdomKeysReMind;
import net.minecraft.server.level.ServerPlayer;
import online.remind.remind.gunbreaker.GunbreakerFinish;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.MovementAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.api.utils.TimePairList;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Armatures;

final class GunbladeAnimations {
    private GunbladeAnimations() {}

    static AnimationAccessor<StaticAnimation> IDLE;
    static AnimationAccessor<MovementAnimation> WALK, RUN;
    static AnimationAccessor<ComboAttackAnimation> AUTO1, AUTO2, AUTO3, FINISHER, BEAT_FANG;

    private static AnimationAccessor<ActionAnimation> RENZOKUKEN, LION_HEART;

    private static ActionAnimation burst(AnimationAccessor<ActionAnimation> accessor) {
        ActionAnimation action = new ActionAnimation(.025F, accessor, Armatures.BIPED);
        action.addProperty(AnimationProperty.ActionAnimationProperty.STOP_MOVEMENT, true);
        action.addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL, false);
        return action;
    }

    static void register(AnimationManager.AnimationRegistryEvent event) {
        event.newBuilder(KingdomKeysReMind.MODID, builder -> {
            RageAnimations.register(builder);
            CommandStyleAnimations.register(builder);
            online.remind.remind.integration.epicfight.BbsFinishAnimations.register(builder);
            RENZOKUKEN = builder.nextAccessor("biped/gunblade/renzokuken", GunbladeAnimations::burst);
            LION_HEART = builder.nextAccessor("biped/gunblade/lion_heart_finish", GunbladeAnimations::burst);
            GunbreakerFinish.motion = new GunbreakerFinish.Motion() {
                public boolean play(ServerPlayer player, boolean lion) {
                    ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player,ServerPlayerPatch.class);
                    if (patch == null || !patch.isEpicFightMode()) return false;
                    patch.playAnimationSynchronized(lion ? LION_HEART : RENZOKUKEN, 0F);
                    return true;
                }

                public void stop(ServerPlayer player, boolean lion) {
                    ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player,ServerPlayerPatch.class);
                    if (patch != null) patch.stopPlaying(lion ? LION_HEART : RENZOKUKEN);
                }
            };
            IDLE = builder.nextAccessor("biped/gunblade/gunblade_idle", a -> new StaticAnimation(true, a, Armatures.BIPED));
            WALK = builder.nextAccessor("biped/gunblade/gunblade_walk", a -> new MovementAnimation(true, a, Armatures.BIPED));
            RUN = builder.nextAccessor("biped/gunblade/gunblade_run", a -> new MovementAnimation(true, a, Armatures.BIPED));
            AUTO1 = attack(builder, "sb_auto1", .065F, .19F, .48F);
            AUTO2 = attack(builder, "sb_auto2", .22F, .395F, .42F);
            AUTO3 = attack(builder, "sb_auto3", .265F, .645F, .655F);
            FINISHER = builder.nextAccessor("biped/gunblade/sb_finisher_fit", a ->
                    new ComboAttackAnimation(.04F, a, Armatures.BIPED,
                            phase(0F, .001F, .047F, .74F),
                            phase(.74F, .86F, 1.055F, 1.15F),
                            phase(1.15F, 1.17F, 1.33F, 1.39F),
                            phase(1.39F, 1.41F, 1.54F, 3.06F))
                            .addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR, 0F)
                            .addProperty(AnimationProperty.ActionAnimationProperty.STOP_MOVEMENT, true)
                            .addProperty(AttackAnimationProperty.FIXED_MOVE_DISTANCE, true));
            BEAT_FANG = builder.nextAccessor("biped/gunblade/beat_fang", a ->
                    new ComboAttackAnimation(.04F, a, Armatures.BIPED, beatFangPhases())
                            .addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR, 0F)
                            .addProperty(AnimationProperty.ActionAnimationProperty.STOP_MOVEMENT, true)
                            .addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL, true)
                            .addProperty(AnimationProperty.ActionAnimationProperty.NO_GRAVITY_TIME,
                                    TimePairList.create(0F, 140F / 30F))
                            .addProperty(AttackAnimationProperty.FIXED_MOVE_DISTANCE, true));
        });
    }

    // Keep the swept volume local to these attacks. The rig supplies Tool_R.
    private static MultiOBBCollider blade() {
        return new MultiOBBCollider(6, .44, .50, 1.08, 0, 0, -1.07);
    }

    private static Phase phase(float start, float hit, float end, float recovery) {
        return new Phase(start, start, hit, end, recovery, recovery, Armatures.BIPED.get().toolR, blade());
    }

    private static Phase[] beatFangPhases() {
        // One continuous 155-frame source animation, with independent hit windows at the
        // eleven weapon-velocity peaks. The gaps stay inside this action so they do not
        // require eleven separate combo inputs.
        int[] hitFrames = {12, 29, 54, 64, 72, 88, 110, 115, 122, 128, 135};
        float fps = 30F;
        float animationEnd = 154F / fps;
        Phase[] phases = new Phase[hitFrames.length];

        for (int i = 0; i < hitFrames.length; i++) {
            float phaseStart = i == 0 ? 0F : (hitFrames[i - 1] + hitFrames[i]) / (2F * fps);
            float phaseEnd = i == hitFrames.length - 1
                    ? animationEnd
                    : (hitFrames[i] + hitFrames[i + 1]) / (2F * fps);
            float preDelay = Math.max(phaseStart, (hitFrames[i] - 2F) / fps);
            float contact = Math.min(phaseEnd, (hitFrames[i] + 1F) / fps);
            float recovery = i == hitFrames.length - 1
                    ? Math.min(phaseEnd, (hitFrames[i] + 5F) / fps)
                    : phaseEnd;

            Phase phase = new Phase(phaseStart, phaseStart, preDelay, contact, recovery, phaseEnd,
                    Armatures.BIPED.get().toolR, blade());
            phase.addProperty(AttackPhaseProperty.DAMAGE_MODIFIER,
                    ValueModifier.multiplier(i == hitFrames.length - 1 ? .50F : .15F));
            phase.addProperty(AttackPhaseProperty.IMPACT_MODIFIER,
                    ValueModifier.multiplier(i == hitFrames.length - 1 ? 1.5F : .5F));
            phases[i] = phase;
        }

        return phases;
    }

    private static AnimationAccessor<ComboAttackAnimation> attack(AnimationManager.AnimationBuilder builder,
            String id, float hit, float end, float recovery) {
        return builder.nextAccessor("biped/gunblade/" + id, a ->
                new ComboAttackAnimation(.04F, 0F, hit, end, recovery, blade(), Armatures.BIPED.get().toolR, a, Armatures.BIPED)
                        .addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR, 0F)
                        .addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL,false)
                        .addProperty(AnimationProperty.ActionAnimationProperty.STOP_MOVEMENT, true));
    }
}
