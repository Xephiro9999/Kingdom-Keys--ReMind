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
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.animation.types.AirSlashAnimation;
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

    static AnimationAccessor<ComboAttackAnimation> EX_CLEAVE, EX_SECOND, EX_RETURN, EX_CRUSH;
    static AnimationAccessor<DashAttackAnimation> EX_SPRINT;
    static AnimationAccessor<AirSlashAnimation> EX_AIR;
    static AnimationAccessor<StaticAnimation> EX_IDLE;
    static AnimationAccessor<MovementAnimation> EX_WALK, EX_RUN;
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
        EX_IDLE = b.nextAccessor(PATH+"ex_idle", a -> held(new StaticAnimation(true,a,Armatures.BIPED)));
        EX_WALK = b.nextAccessor(PATH+"ex_walk", a -> held(new MovementAnimation(true,a,Armatures.BIPED) {
            @Override
            public float getPlaySpeed(yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch<?> patch,
                                      yesman.epicfight.api.animation.types.DynamicAnimation animation) {
                if (animation.isLinkAnimation()) return 1F;
                // Smoothed vanilla limb speed is four times the horizontal blocks per tick.
                float speed=patch.getOriginal().walkAnimation.speed();
                return Math.clamp(speed * 5F * .6F / 1.95F, .15F, 1.65F);
            }
        }));
        EX_RUN = b.nextAccessor(PATH+"ex_run", a -> held(new MovementAnimation(true,a,Armatures.BIPED)));
        EX_CLEAVE = b.nextAccessor(PATH+"ex_attack_1", a -> step(new ComboAttackAnimation(.05F,a,Armatures.BIPED,blade(9,13,16,46)), 1.25F, 3, 11, 46));
        EX_SECOND = b.nextAccessor(PATH+"ex_attack_2", a -> cloud(new ComboAttackAnimation(.05F,a,Armatures.BIPED,blade(4,8,15,40))));
        EX_RETURN = b.nextAccessor(PATH+"ex_attack_3", a -> step(new ComboAttackAnimation(.05F,a,Armatures.BIPED,blade(8,13,23,44)), 1.15F, 2, 10, 44));
        EX_CRUSH = b.nextAccessor(PATH+"ex_finish_1", a -> cloud(new ComboAttackAnimation(.05F,a,Armatures.BIPED,blade(14,21,34,48))));
        EX_SPRINT = b.nextAccessor(PATH+"ex_sprint", a -> sprint(a));
        EX_AIR = b.nextAccessor(PATH+"ex_air", a -> cloudAir(a));
        // Keep 704A registered for older resource overlays. 704B descends and 704C recovers.
        for (String id : new String[]{"ex_cross_slash","ex_braver_a","ex_braver_b","ex_braver_c"})
            FINISH.put(id,b.nextAccessor(PATH+id,CommandStyleAnimations::finish));
        FINISH.put("ex_soldier", b.nextAccessor(PATH + "ex_soldier_finish", CommandStyleAnimations::finish));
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

    // Tool_R points down local -Z. The reference tip is 1.575 blocks from the grip.
    private static Phase blade(int start,int end,int recover,int last) {
        return new Phase(0F,0F,start/30F,end/30F,recover/30F,last/30F,InteractionHand.MAIN_HAND,
                new JointColliderPair(Armatures.BIPED.get().toolR,new MultiOBBCollider(10,.26,.32,.82,0,0,-.84)));
    }

    private static <T extends yesman.epicfight.api.animation.types.AttackAnimation> T cloud(T motion) {
        motion.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR,0F);
        return pose(motion);
    }

    // 620A at 30 fps. Each pass can contact a target once.
    private static AirSlashAnimation cloudAir(AnimationAccessor<AirSlashAnimation> a) {
        var motion = cloud(new AirSlashAnimation(.05F, a, Armatures.BIPED,
                airPass(0, 7, 10, 11, 11),
                airPass(11, 13, 16, 17, 17),
                airPass(17, 19, 24, 30, 56)));
        // Split AirSlash's 1.5x damage across the three passes.
        for (int i = 0; i < 3; i++) {
            motion.addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(.5F), i);
        }
        motion.addProperty(AnimationProperty.ActionAnimationProperty.NO_GRAVITY_TIME,
                TimePairList.create(4F / 30F, 24F / 30F));
        return motion;
    }

    private static Phase airPass(int start, int hit, int end, int recover, int last) {
        return new Phase(start/30F,start/30F,hit/30F,end/30F,recover/30F,last/30F,InteractionHand.MAIN_HAND,
                new JointColliderPair(Armatures.BIPED.get().toolR,new MultiOBBCollider(10,.26,.32,.82,0,0,-.84)));
    }

    // Smooth forward step through contact. Keep the rest of the clip stationary.
    private static ComboAttackAnimation step(ComboAttackAnimation motion, float distance, int first, int contact, int last) {
        Keyframe[] frames=new Keyframe[contact-first+3];
        frames[0]=new Keyframe(0F,JointTransform.empty());
        for (int frame=first;frame<=contact;frame++) {
            float u=(float)(frame-first)/(contact-first);
            float z=-distance*u*u*(3F-2F*u);
            frames[frame-first+1]=new Keyframe(frame/30F,
                    JointTransform.translation(new yesman.epicfight.api.utils.math.Vec3f(0,0,z)));
        }
        frames[frames.length-1]=new Keyframe(last/30F,
                JointTransform.translation(new yesman.epicfight.api.utils.math.Vec3f(0,0,-distance)));
        motion.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR,0F);
        motion.addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL,false);
        motion.addProperty(AnimationProperty.ActionAnimationProperty.AFFECT_SPEED,false);
        motion.addProperty(AnimationProperty.ActionAnimationProperty.COORD,new TransformSheet(frames));
        motion.addProperty(AnimationProperty.ActionAnimationProperty.COORD_SET_BEGIN,
                yesman.epicfight.api.animation.property.MoveCoordFunctions.RAW_COORD);
        return held(motion);
    }

    // 610A trans_include at 30 Hz. Positive source Z is forward, local EFM forward is -Z.
    private static DashAttackAnimation sprint(AnimationAccessor<DashAttackAnimation> a) {
        float[] distance = {0,0,0,0,0,0,0,0,0,0,0,0,0,1.2559F,2.4844F,3.6758F,
                4.8164F,5.9062F,6.9258F,7.875F,8.7344F,9.5F,10.1641F,10.7188F,
                11.1484F,11.4766F,11.7422F,11.9609F,12.125F,12.2578F,12.3516F,
                12.4219F,12.4922F,12.5078F,12.5495F,12.5911F,12.6328F,12.6562F,12.6797F,12.7031F};
        Keyframe[] frames = new Keyframe[distance.length+1];
        for (int i=0;i<frames.length;i++) {
            float z=-distance[Math.min(i,distance.length-1)];
            frames[i]=new Keyframe((i==distance.length ? 54 : i)/30F,
                    JointTransform.translation(new yesman.epicfight.api.utils.math.Vec3f(0,0,z)));
        }
        var dash=new DashAttackAnimation(.05F,a,Armatures.BIPED,blade(12,22,30,54));
        dash.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR,0F);
        dash.addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL,false);
        dash.addProperty(AnimationProperty.ActionAnimationProperty.AFFECT_SPEED,false);
        dash.addProperty(AnimationProperty.ActionAnimationProperty.COORD,new TransformSheet(frames));
        dash.addProperty(AnimationProperty.ActionAnimationProperty.COORD_SET_BEGIN,
                yesman.epicfight.api.animation.property.MoveCoordFunctions.RAW_COORD);
        return held(dash);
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
