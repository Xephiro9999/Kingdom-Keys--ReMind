package online.remind.remind.integration.epicfight.init;

import online.remind.remind.KingdomKeysReMind;
import net.minecraft.server.level.ServerPlayer;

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

import net.minecraft.world.InteractionHand;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.model.armature.types.ToolHolderArmature;

import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.Keyframe;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;

public final class CommandStyleAnimations {
    private CommandStyleAnimations() {}
    private static final String PATH = "biped/command_style/";
    private static final java.util.Map<String,AnimationAccessor<ActionAnimation>> FINISH = new java.util.HashMap<>();
    private static final AnimationEvent.E0 KEEP_IN_HAND = (patch, animation, args) -> {
        if (patch.getArmature() instanceof ToolHolderArmature holder) {
            var joint = holder.rightToolJoint();
            if (joint != null && patch.getParentJointOfHand(InteractionHand.MAIN_HAND) != joint)
                patch.setParentJointOfHand(InteractionHand.MAIN_HAND, joint);
        }
    };

    private static <T extends StaticAnimation> T held(T clip) {
        clip.addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS,
            AnimationEvent.SimpleEvent.create(KEEP_IN_HAND, AnimationEvent.Side.CLIENT));
        clip.addEvents(StaticAnimationProperty.TICK_EVENTS,
            AnimationEvent.SimpleEvent.create(KEEP_IN_HAND, AnimationEvent.Side.CLIENT));
        return clip;
    }

    static AnimationAccessor<ComboAttackAnimation> FEVER_PITCH_1;
    static AnimationAccessor<ComboAttackAnimation> FEVER_PITCH_2;
    static AnimationAccessor<ComboAttackAnimation> FEVER_PITCH_3;
    static AnimationAccessor<ComboAttackAnimation> FEVER_PITCH_4;
    static AnimationAccessor<ComboAttackAnimation> FEVER_PITCH_5;
    static AnimationAccessor<ComboAttackAnimation> CRITICAL_IMPACT_1;
    static AnimationAccessor<ComboAttackAnimation> CRITICAL_IMPACT_2;
    static AnimationAccessor<ComboAttackAnimation> CRITICAL_IMPACT_3;
    static AnimationAccessor<ComboAttackAnimation> CRITICAL_IMPACT_4;
    static AnimationAccessor<ComboAttackAnimation> SPELLWEAVER_1;
    static AnimationAccessor<ComboAttackAnimation> SPELLWEAVER_2;
    static AnimationAccessor<ComboAttackAnimation> SPELLWEAVER_3;
    static AnimationAccessor<ComboAttackAnimation> SPELLWEAVER_4;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_1;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_2;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_3;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_4;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_1;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_2;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_3;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_4;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_1;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_2;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_3;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_4;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_VENTUS_1;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_VENTUS_2;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_VENTUS_3;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_VENTUS_4;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_AQUA_1;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_AQUA_2;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_AQUA_3;
    static AnimationAccessor<ComboAttackAnimation> FIRESTORM_AQUA_4;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_TERRA_1;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_TERRA_2;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_TERRA_3;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_TERRA_4;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_VENTUS_1;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_VENTUS_2;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_VENTUS_3;
    static AnimationAccessor<ComboAttackAnimation> DIAMOND_DUST_VENTUS_4;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_TERRA_1;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_TERRA_2;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_TERRA_3;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_TERRA_4;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_AQUA_1;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_AQUA_2;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_AQUA_3;
    static AnimationAccessor<ComboAttackAnimation> THUNDER_BOLT_AQUA_4;
    static AnimationAccessor<StaticAnimation> TERRA_IDLE;
    static AnimationAccessor<MovementAnimation> TERRA_WALK;
    static AnimationAccessor<MovementAnimation> TERRA_RUN;
    static AnimationAccessor<StaticAnimation> VENTUS_IDLE;
    static AnimationAccessor<MovementAnimation> VENTUS_WALK;
    static AnimationAccessor<MovementAnimation> VENTUS_RUN;
    static AnimationAccessor<StaticAnimation> AQUA_IDLE;
    static AnimationAccessor<MovementAnimation> AQUA_WALK;
    static AnimationAccessor<MovementAnimation> AQUA_RUN;

    static AnimationAccessor<ComboAttackAnimation> DARK_IMPULSE_1, DARK_IMPULSE_2, DARK_IMPULSE_3,
            DARK_IMPULSE_4, DARK_IMPULSE_5;

    private static AnimationAccessor<ComboAttackAnimation> claw(AnimationManager.AnimationBuilder builder,
            String name, int contact, int end, boolean blade) {
        return builder.nextAccessor(PATH + name, a -> {
            var rig = Armatures.BIPED.get();
            var fist = new JointColliderPair(rig.handL, blade ? new MultiOBBCollider(9,.27,.31,.27,0,.25,0) : new DarkHand());
            var sword = new JointColliderPair(rig.toolR, new MultiOBBCollider(7,.42,.46,1.08,0,0,-1));
            // One phase owns both colliders and the per-strike target list.
            var phase = new Phase(0F,0F,(blade?contact-3:13)/30F,(blade?contact+4:32)/30F,(blade?contact+10:40)/30F,end/30F,
                    InteractionHand.MAIN_HAND, blade ? new JointColliderPair[]{sword,fist} : new JointColliderPair[]{fist});
            var attack = new ComboAttackAnimation(.035F,a,Armatures.BIPED,phase);
            attack.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR,0F);
            return pose(attack);
        });
    }

    static void register(AnimationManager.AnimationBuilder b) {
        DARK_IMPULSE_1 = swing(b,"dark_impulse_1",9,35);
        DARK_IMPULSE_2 = swing(b,"dark_impulse_2",10,33);
        DARK_IMPULSE_3 = claw(b,"dark_impulse_3",10,28,true);
        DARK_IMPULSE_4 = claw(b,"dark_impulse_4",15,45,true);
        DARK_IMPULSE_5 = claw(b,"dark_impulse_5",12,50,false);
        FINISH.put("dark_impulse",b.nextAccessor(PATH+"dark_impulse_finish",CommandStyleAnimations::finish));

        TERRA_IDLE = b.nextAccessor(PATH + "terra_idle", a -> held(new StaticAnimation(true, a, Armatures.BIPED)));
        TERRA_WALK = b.nextAccessor(PATH + "terra_walk", a -> held(new MovementAnimation(true, a, Armatures.BIPED)));
        TERRA_RUN = b.nextAccessor(PATH + "terra_run", a -> held(new MovementAnimation(true, a, Armatures.BIPED)));
        VENTUS_IDLE = b.nextAccessor(PATH + "ventus_idle", a -> held(new StaticAnimation(true, a, Armatures.BIPED)));
        VENTUS_WALK = b.nextAccessor(PATH + "ventus_walk", a -> held(new MovementAnimation(true, a, Armatures.BIPED)));
        VENTUS_RUN = b.nextAccessor(PATH + "ventus_run", a -> held(new MovementAnimation(true, a, Armatures.BIPED)));
        AQUA_IDLE = b.nextAccessor(PATH + "aqua_idle", a -> held(new StaticAnimation(true, a, Armatures.BIPED)));
        AQUA_WALK = b.nextAccessor(PATH + "aqua_walk", a -> held(new MovementAnimation(true, a, Armatures.BIPED)));
        AQUA_RUN = b.nextAccessor(PATH + "aqua_run", a -> held(new MovementAnimation(true, a, Armatures.BIPED)));
        FEVER_PITCH_1 = swing(b, "fever_pitch_1", 9, 25);
        FEVER_PITCH_2 = swing(b, "fever_pitch_2", 14, 25);
        FEVER_PITCH_3 = swing(b, "fever_pitch_3", 12, 28);
        FEVER_PITCH_4 = swing(b, "fever_pitch_4", 5, 25);
        FEVER_PITCH_5 = swing(b, "fever_pitch_5", 18, 38);
        FINISH.put("fever_pitch", b.nextAccessor(PATH + "fever_pitch_finish", CommandStyleAnimations::finish));
        CRITICAL_IMPACT_1 = swing(b, "critical_impact_1", 9, 30);
        CRITICAL_IMPACT_2 = swing(b, "critical_impact_2", 9, 35);
        CRITICAL_IMPACT_3 = swing(b, "critical_impact_3", 10, 33);
        CRITICAL_IMPACT_4 = swing(b, "critical_impact_4", 21, 44);
        FINISH.put("critical_impact", b.nextAccessor(PATH + "critical_impact_finish", CommandStyleAnimations::finish));
        SPELLWEAVER_1 = swing(b, "spellweaver_1", 10, 27);
        SPELLWEAVER_2 = swing(b, "spellweaver_2", 11, 30);
        SPELLWEAVER_3 = swing(b, "spellweaver_3", 13, 34);
        SPELLWEAVER_4 = swing(b, "spellweaver_4", 15, 36);
        FINISH.put("spellweaver", b.nextAccessor(PATH + "spellweaver_finish", CommandStyleAnimations::finish));
        DIAMOND_DUST_1 = swing(b, "diamond_dust_1", 17, 46);
        DIAMOND_DUST_2 = swing(b, "diamond_dust_2", 12, 29);
        DIAMOND_DUST_3 = swing(b, "diamond_dust_3", 8, 32);
        DIAMOND_DUST_4 = swing(b, "diamond_dust_4", 17, 40);
        FINISH.put("diamond_dust", b.nextAccessor(PATH + "diamond_dust_finish", CommandStyleAnimations::finish));
        THUNDER_BOLT_1 = swing(b, "thunder_bolt_1", 26, 50);
        THUNDER_BOLT_2 = swing(b, "thunder_bolt_2", 26, 47);
        THUNDER_BOLT_3 = swing(b, "thunder_bolt_3", 10, 28);
        THUNDER_BOLT_4 = swing(b, "thunder_bolt_4", 8, 28);
        FINISH.put("thunder_bolt", b.nextAccessor(PATH + "thunder_bolt_finish", CommandStyleAnimations::finish));
        FIRESTORM_1 = swing(b, "firestorm_1", 9, 35);
        FIRESTORM_2 = swing(b, "firestorm_2", 10, 33);
        FIRESTORM_3 = swing(b, "firestorm_3", 15, 45);
        FIRESTORM_4 = swing(b, "firestorm_4", 16, 40);
        FINISH.put("firestorm", b.nextAccessor(PATH + "firestorm_finish", CommandStyleAnimations::finish));
        FIRESTORM_VENTUS_1 = swing(b, "firestorm_ventus_1", 9, 25);
        FIRESTORM_VENTUS_2 = swing(b, "firestorm_ventus_2", 14, 25);
        FIRESTORM_VENTUS_3 = swing(b, "firestorm_ventus_3", 15, 44);
        FIRESTORM_VENTUS_4 = swing(b, "firestorm_ventus_4", 16, 39);
        FINISH.put("firestorm_ventus", b.nextAccessor(PATH + "firestorm_ventus_finish", CommandStyleAnimations::finish));
        FIRESTORM_AQUA_1 = swing(b, "firestorm_aqua_1", 10, 27);
        FIRESTORM_AQUA_2 = swing(b, "firestorm_aqua_2", 13, 29);
        FIRESTORM_AQUA_3 = swing(b, "firestorm_aqua_3", 17, 46);
        FIRESTORM_AQUA_4 = swing(b, "firestorm_aqua_4", 17, 40);
        FINISH.put("firestorm_aqua", b.nextAccessor(PATH + "firestorm_aqua_finish", CommandStyleAnimations::finish));
        DIAMOND_DUST_TERRA_1 = swing(b, "diamond_dust_terra_1", 15, 45);
        DIAMOND_DUST_TERRA_2 = swing(b, "diamond_dust_terra_2", 10, 30);
        DIAMOND_DUST_TERRA_3 = swing(b, "diamond_dust_terra_3", 8, 28);
        DIAMOND_DUST_TERRA_4 = swing(b, "diamond_dust_terra_4", 16, 40);
        FINISH.put("diamond_dust_terra", b.nextAccessor(PATH + "diamond_dust_terra_finish", CommandStyleAnimations::finish));
        DIAMOND_DUST_VENTUS_1 = swing(b, "diamond_dust_ventus_1", 15, 44);
        DIAMOND_DUST_VENTUS_2 = swing(b, "diamond_dust_ventus_2", 11, 28);
        DIAMOND_DUST_VENTUS_3 = swing(b, "diamond_dust_ventus_3", 8, 28);
        DIAMOND_DUST_VENTUS_4 = swing(b, "diamond_dust_ventus_4", 16, 39);
        FINISH.put("diamond_dust_ventus", b.nextAccessor(PATH + "diamond_dust_ventus_finish", CommandStyleAnimations::finish));
        THUNDER_BOLT_TERRA_1 = swing(b, "thunder_bolt_terra_1", 26, 50);
        THUNDER_BOLT_TERRA_2 = swing(b, "thunder_bolt_terra_2", 26, 47);
        THUNDER_BOLT_TERRA_3 = swing(b, "thunder_bolt_terra_3", 10, 30);
        THUNDER_BOLT_TERRA_4 = swing(b, "thunder_bolt_terra_4", 8, 28);
        FINISH.put("thunder_bolt_terra", b.nextAccessor(PATH + "thunder_bolt_terra_finish", CommandStyleAnimations::finish));
        THUNDER_BOLT_AQUA_1 = swing(b, "thunder_bolt_aqua_1", 26, 50);
        THUNDER_BOLT_AQUA_2 = swing(b, "thunder_bolt_aqua_2", 26, 47);
        THUNDER_BOLT_AQUA_3 = swing(b, "thunder_bolt_aqua_3", 13, 29);
        THUNDER_BOLT_AQUA_4 = swing(b, "thunder_bolt_aqua_4", 8, 32);
        FINISH.put("thunder_bolt_aqua", b.nextAccessor(PATH + "thunder_bolt_aqua_finish", CommandStyleAnimations::finish));
    }

    private static <T extends ActionAnimation> T pose(T action) {
        action.addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL,false);
        action.addProperty(AnimationProperty.ActionAnimationProperty.COORD,new TransformSheet(new Keyframe[]{
                new Keyframe(0F,JointTransform.empty()),new Keyframe(4F,JointTransform.empty())}));
        return held(action);
    }

    private static ActionAnimation finish(AnimationAccessor<ActionAnimation> a) {
        var clip = new ActionAnimation(.025F,a,Armatures.BIPED);
        clip.addProperty(AnimationProperty.ActionAnimationProperty.STOP_MOVEMENT,false);
        return pose(clip);
    }

    private static AnimationAccessor<ComboAttackAnimation> swing(AnimationManager.AnimationBuilder b,
            String id,int strike,int last) {
        return b.nextAccessor(PATH+id,a->{
            var rig=Armatures.BIPED.get();
            Phase hit=new Phase(0F,0F,(strike-3)/30F,(strike+4)/30F,Math.min(last-1,strike+10)/30F,last/30F,
                    InteractionHand.MAIN_HAND,
                    new JointColliderPair(rig.toolR,new MultiOBBCollider(7,.42,.46,1.08,0,0,-1.0)));
            var motion=new ComboAttackAnimation(.035F,a,Armatures.BIPED,hit);
            motion.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR,0F);
            return pose(motion);
        });
    }

    public static void play(ServerPlayer player,String id) {
        ServerPlayerPatch patch=EpicFightCapabilities.getEntityPatch(player,ServerPlayerPatch.class);
        var clip=FINISH.get(id);
        if (clip!=null && patch!=null && patch.isEpicFightMode()) patch.playAnimationSynchronized(clip,0F);
    }
}
