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

final class RageAnimations {
    private RageAnimations() {}
    static AnimationAccessor<StaticAnimation> IDLE;
    static AnimationAccessor<MovementAnimation> WALK, RUN;
    static AnimationAccessor<ComboAttackAnimation> A1,A2,A3,A4,F3,AIR1,AIR2;
    static AnimationAccessor<ActionAnimation> RISKCHARGE, FINISH_RC;
    private static java.util.List<AnimationAccessor<ComboAttackAnimation>> openers, finishers;
    private static final String PATH="biped/rage/";
    // Reattach on entry and after equipment changes during a looping pose.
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

    static void register(AnimationManager.AnimationBuilder b){
            IDLE=b.nextAccessor(PATH+"rage_idle",a->held(new StaticAnimation(true,a,Armatures.BIPED)));
            WALK=b.nextAccessor(PATH+"rage_walk",a->held(new MovementAnimation(true,a,Armatures.BIPED)));
            RUN=b.nextAccessor(PATH+"rage_run",a->held(new MovementAnimation(true,a,Armatures.BIPED)));
            A1=attack(b,"rage_attack_1",25,25,29,false, 5,15, 19,24);
            AIR1=attack(b,"rage_air_attack_1",25,32,41,true, 3,7, 11,15, 19,22, 25,29);
            A2=attack(b,"rage_attack_2",25,27,37,false, 7,11, 14,17, 20,24);
            AIR2=attack(b,"rage_air_attack_2",25,27,37,true, 7,11, 14,17, 20,24);
            A3=attack(b,"rage_attack_3",25,34,41,true, 7,11, 14,18, 21,26);
            A4=attack(b,"rage_attack_4",18,25,27,true, 2,4, 6,8, 10,12, 14,16, 18,20, 22,24);
            F3=attack(b,"rage_finish_3",27,74,79,true, 4,11, 15,21, 25,31, 35,42, 47,51);
            openers=java.util.List.of(A1,
                    charged(b,"rage_attack_1",1,25,27,29,false, 5,12, 16,20, 23,26),
                    charged(b,"rage_attack_1",2,25,28,29,false, 5,9, 12,15, 18,21, 24,27),
                    charged(b,"rage_attack_1",3,25,29,29,false, 4,6.6F, 9.4F,12, 14.8F,17.4F, 20.2F,22.8F, 25.6F,28.2F));
            finishers=java.util.List.of(F3,burst(b,1),burst(b,2),burst(b,3));
            RISKCHARGE=b.nextAccessor(PATH+"rage_riskcharge",RageAnimations::charge);
            FINISH_RC=b.nextAccessor(PATH+"rage_finish_rc",a->{
                var clip=new ActionAnimation(.05F,a,Armatures.BIPED);
                clip.addProperty(AnimationProperty.ActionAnimationProperty.STOP_MOVEMENT,true);
                clip.addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL,false);
                clip.addProperty(AnimationProperty.ActionAnimationProperty.NO_GRAVITY_TIME,TimePairList.create(0F,107F/30F));
                return held(clip);
            });
    }
    static void playBurst(ServerPlayer p) {
        chains.remove(p);
        var patch=EpicFightCapabilities.getEntityPatch(p,ServerPlayerPatch.class);
        if (patch!=null && patch.isEpicFightMode() && FINISH_RC!=null)
            patch.playAnimationSynchronized(FINISH_RC,0F);
    }

    static void playRiskcharge(ServerPlayer player) {
        chains.remove(player);
        var patch=EpicFightCapabilities.getEntityPatch(player,ServerPlayerPatch.class);
        if (patch!=null && patch.isEpicFightMode() && RISKCHARGE!=null && EpicRMConditionals.rageActive(patch))
            patch.playAnimationSynchronized(RISKCHARGE,0F);
    }

    private static ActionAnimation charge(AnimationAccessor<ActionAnimation> accessor) {
        var clip=new ActionAnimation(.05F,accessor,Armatures.BIPED);
        clip.addProperty(AnimationProperty.ActionAnimationProperty.STOP_MOVEMENT,true);
        clip.addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL,false);
        clip.addEvents(StaticAnimationProperty.TICK_EVENTS,AnimationEvent.InTimeEvent.create(.4F,
                (AnimationEvent.E0)(patch,animation,args)->{
                    if (patch.getOriginal() instanceof ServerPlayer p)
                        p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL,
                                p.getX(),p.getY()+1,p.getZ(),40,.25,.45,.25,.4);
                },AnimationEvent.Side.SERVER));
        return held(clip);
    }

    private static double reach(int tier) { return 1.7+.4*tier; }

    private static void tendrils(ServerPlayer p,int tier) {
        var dust=new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(.18F,.008F,.22F),1.55F);
        for(int arm=0;arm<2*tier;arm++){
            double angle=arm*Math.PI/tier;
            for(int i=1;i<=7;i++){
                double t=i/7D, r=reach(tier)*t;
                p.serverLevel().sendParticles(dust,p.getX()+Math.cos(angle+t*.65)*r,
                        p.getY()+.9+.48*Math.sin(5*t+arm),p.getZ()+Math.sin(angle+t*.65)*r,
                        3,.065,.065,.065,.01);
            }
        }
    }

    private static final AnimationEvent.E0 PILLAR=(patch,animation,args)->{
        if (!(patch.getOriginal() instanceof ServerPlayer p)) return;
        double yaw=Math.toRadians(p.getYRot());
        double x=p.getX()-1.35*Math.sin(yaw),z=p.getZ()+1.35*Math.cos(yaw);
        var light=new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1F,.58F,.72F),1.4F);
        p.serverLevel().sendParticles(light,x,p.getY()+1.15,z,32,.14,.65,.14,.02);
        p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,x,p.getY()+.3,z,12,.18,.12,.18,.12);
    };

    private static AnimationEvent.E0 darkness(int tier) {
        return (patch,animation,args)->{
            if (!(patch.getOriginal() instanceof ServerPlayer player)) return;
            tendrils(player,tier);
            var level=player.serverLevel();
            double x=player.getX(), y=player.getY()+player.getBbHeight()*.54, z=player.getZ();
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK,x,y,z,64,.25,.20,.25,.20);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL,x,y,z,46,.48,.38,.48,.42);
            level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(
                    new org.joml.Vector3f(.85F,.02F,.09F),1.35F),x,y,z,28,.62,.45,.62,.16);
        };
    }

    private static AnimationAccessor<ComboAttackAnimation> burst(AnimationManager.AnimationBuilder b,int tier) {
        return charged(b,"rage_finish_3",tier,27,74,79,true, 4,11, 15,21, 25,31, 35,42, 47,51);
    }

    // Each pair is a contact interval in source frames. Gaps release the hit list
    // between swings. Keep the combo locked through the last contact.
    private static AnimationAccessor<ComboAttackAnimation> attack(AnimationManager.AnimationBuilder b,
            String name,float rate,int recovery,int frames,boolean aerial,float... windows){
        return charged(b,name,0,rate,recovery,frames,aerial,windows);
    }

    private static AnimationAccessor<ComboAttackAnimation> charged(AnimationManager.AnimationBuilder b,
            String name,int tier,float rate,int recovery,int frames,boolean aerial,float... windows) {
        String path=tier==0?name:name+"_rc"+tier;
        return b.nextAccessor(PATH+path,a->{
            var rig=Armatures.BIPED.get();
            boolean pivot=name.equals("rage_attack_3"), finish=name.equals("rage_finish_3");
            Phase[] phases=new Phase[windows.length/2];
            for(int i=0;i<phases.length;i++){
                boolean last=i==phases.length-1;
                // Keep the outgoing collider active for its final swept collision check.
                float start=i==0?0F:windows[2*i-1]/rate+.055F;
                float hit=windows[2*i]/rate, end=windows[2*i+1]/rate;
                JointColliderPair[] colliders;
                boolean opener=name.equals("rage_attack_1");
                if(opener && i>=2){
                    colliders=new JointColliderPair[]{
                        new JointColliderPair(rig.rootJoint,new MultiOBBCollider(3,.8,1.35,.8,0,0,-1.35))};
                }else if(finish && last){
                    colliders=new JointColliderPair[]{
                        new JointColliderPair(rig.rootJoint,new MultiOBBCollider(3,reach(tier),1.25,reach(tier),0,0,0))};
                }else if(pivot){
                    colliders=new JointColliderPair[]{
                        new JointColliderPair(rig.toolR,new MultiOBBCollider(6,.30,.32,.74,0,0,-.68)),
                        new JointColliderPair(rig.legR,new MultiOBBCollider(8,.34,.51,.34,0,.20,0)),
                        new JointColliderPair(rig.legL,new MultiOBBCollider(8,.34,.51,.34,0,.20,0))};
                }else{
                    colliders=new JointColliderPair[]{
                        new JointColliderPair(rig.toolR,new MultiOBBCollider(7,.40,.46,1.04,0,0,-1.02))};
                }
                Phase phase=new Phase(start,start,hit,end,last?recovery/rate:end+.055F,last?frames/rate:end+.055F,
                        InteractionHand.MAIN_HAND,colliders);
                float weight=1F/phases.length;
                // Relative to one uncharged step, independent of the RC strength buff.
                if(opener) weight=i<2 ? .5F : .20F;
                if(finish) weight=last ? .46F+.10F*tier : .54F/(phases.length-1);
                phase.addProperty(AttackPhaseProperty.DAMAGE_MODIFIER,ValueModifier.multiplier(weight));
                if(!last)phase.addProperty(AttackPhaseProperty.STUN_TYPE,yesman.epicfight.world.damagesource.StunType.NONE);
                phases[i]=phase;
            }
            ComboAttackAnimation action=new ComboAttackAnimation(.04F,a,Armatures.BIPED,phases);
            action.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR,0F);
            action.addProperty(AnimationProperty.ActionAnimationProperty.STOP_MOVEMENT,true);
            action.addProperty(AnimationProperty.ActionAnimationProperty.MOVE_VERTICAL,false);
            if(pivot)action.addProperty(AnimationProperty.ActionAnimationProperty.COORD,new TransformSheet(
                    new Keyframe[]{new Keyframe(0F,JointTransform.empty()),new Keyframe(frames/rate,JointTransform.empty())}));
            if(aerial)action.addProperty(AnimationProperty.ActionAnimationProperty.NO_GRAVITY_TIME,
                    TimePairList.create(0F,(recovery+2)/rate));
            if(name.equals("rage_attack_1")){
                for(int i=2;i<phases.length;i++)
                    action.addEvents(StaticAnimationProperty.TICK_EVENTS,
                            AnimationEvent.InTimeEvent.create(windows[i*2]/rate,PILLAR,AnimationEvent.Side.SERVER));
            }
            if(finish)action.addEvents(StaticAnimationProperty.TICK_EVENTS,
                    AnimationEvent.InTimeEvent.create(windows[windows.length-2]/rate,darkness(tier),AnimationEvent.Side.SERVER));
            return held(action);
        });
    }
    static AnimationAccessor<ComboAttackAnimation> select(boolean air,int step){
        return switch(step){
            case 0 -> air?AIR1:A1;
            case 1 -> air?AIR2:A2;
            case 2 -> A3;
            case 3 -> A4;
            case 4 -> F3;
            default -> throw new IllegalArgumentException("Rage step "+step);
        };
    }
    private record Chain(boolean air,int step,long expires){}
    private static int nextStep(Chain previous, boolean air, long now) {
        if (previous == null || now > previous.expires) return 0;
        // Only the first two attacks depend on stance. A step or landing
        // during the shared sequence must not consume the pending finisher.
        if (previous.step < 2 && previous.air != air) return 0;
        return previous.step;
    }

    private static Chain advance(boolean air, int step, long now) {
        if (step == 4) return null;
        int ticks = switch (step) {
            case 0 -> air ? 41 : 33;
            case 1 -> 37;
            case 2 -> 41;
            case 3 -> 45; // 30 ticks of Attack 4 plus 15 ticks for Finish 3.
            default -> throw new IllegalArgumentException("Rage step " + step);
        };
        return new Chain(air, step + 1, now + ticks);
    }

    private static final java.util.Map<ServerPlayer,Chain> chains=new java.util.WeakHashMap<>();
    // ComboAttacks rejects the FALL living motion before posting COMBO_ATTACK.
    // Change only that state check. Keep the usual costs, cancel flags and stun checks.
    static void allowFall(yesman.epicfight.api.event.types.player.SkillCastEvent event){
        var patch=event.getPlayerPatch();
        if(event.isCanceled() || !(event.getSkillContainer().getSkill() instanceof yesman.epicfight.skill.common.ComboAttacks)
            || !patch.isEpicFightMode() || !EpicRMConditionals.rageActive(patch))return;
        var p=patch.getOriginal();
        if(!p.onGround() && !p.isFallFlying() && !p.isSpectator() && !p.isPassenger()
            && !p.isInWaterOrBubble() && !p.getAbilities().flying && patch.isInAir()
            && patch.getEntityState().canBasicAttack())event.setStateExecutable(true);
    }
    static void onAttack(yesman.epicfight.api.event.types.player.ComboAttackEvent event){
        if(event.isCanceled())return;
        var patch=event.getPlayerPatch();
        ServerPlayer p=patch.getOriginal();
        if (online.remind.remind.finishcommands.RagingBurstSequence.active(p)) {
            event.cancel();
            return;
        }
        if(!patch.isEpicFightMode() || p.isPassenger() || p.isFallFlying() || !EpicRMConditionals.rageActive(patch)){
            chains.remove(p);return;
        }
        long now=p.level().getGameTime();
        boolean air=!p.onGround() && !p.isInWaterOrBubble() && !p.isPassenger() && !p.getAbilities().flying;
        int step=nextStep(chains.get(p),air,now);
        var data=online.remind.remind.capabilities.ModDataRM.getGlobal(p);
        int tier=data==null ? 0 : Math.clamp(data.getRiskchargeCount(),0,3);
        var attack=select(air,step);
        if(step==0 && !air) attack=openers.get(tier);
        if(step==4) attack=finishers.get(tier);
        if(attack==null)return;
        event.cancel();
        if(air){
            p.setDeltaMovement(p.getDeltaMovement().multiply(1,0,1));
            p.hurtMarked=true;
        }
        patch.playAnimationSynchronized(attack,0F);
        Chain next=advance(air,step,now);
        if(next==null)chains.remove(p);
        else chains.put(p,next);
    }
}
