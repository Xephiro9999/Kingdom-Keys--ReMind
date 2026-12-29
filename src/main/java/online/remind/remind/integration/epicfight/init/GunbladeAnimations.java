package online.remind.remind.integration.epicfight.init;

import online.remind.remind.KingdomKeysReMind;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.MovementAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.gameasset.Armatures;

final class GunbladeAnimations {
    private GunbladeAnimations() {}

    static AnimationAccessor<StaticAnimation> IDLE;
    static AnimationAccessor<MovementAnimation> WALK, RUN;
    static AnimationAccessor<ComboAttackAnimation> AUTO1, AUTO2, AUTO3, FINISHER;

    static void register(AnimationManager.AnimationRegistryEvent event) {
        event.newBuilder(KingdomKeysReMind.MODID, builder -> {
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
        });
    }

    // Keep the swept volume local to these attacks. The rig supplies Tool_R.
    private static MultiOBBCollider blade() {
        return new MultiOBBCollider(6, .44, .50, 1.08, 0, 0, -1.07);
    }

    private static Phase phase(float start, float hit, float end, float recovery) {
        return new Phase(start, start, hit, end, recovery, recovery, Armatures.BIPED.get().toolR, blade());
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