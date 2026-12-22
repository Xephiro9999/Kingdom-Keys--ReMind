package online.remind.remind.entity.enemies;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.remind.remind.effect.ModMobEffectsRM;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class IronGiantEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE_CLIP = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_CLIP = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation HURT_CLIP = RawAnimation.begin().thenPlayAndHold("hurt");
    private static final RawAnimation DEATH_CLIP = RawAnimation.begin().thenPlayAndHold("death");
    private static final RawAnimation SLASH_CLIP = RawAnimation.begin().thenPlayAndHold("slash");
    private static final RawAnimation GRAND_CLIP = RawAnimation.begin().thenPlayAndHold("grand_slash");
    private static final RawAnimation GUARD_CLIP = RawAnimation.begin().thenPlayAndHold("mighty_guard");
    private final AnimatableInstanceCache giantCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return giantCache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Keep server combat authoritative. Select animations from the synchronized action.
        controllers.add(new AnimationController<IronGiantEntity>(this, "body", 0, state -> {
            RawAnimation clip;
            double speed = 1;
            if (isDeadOrDying()) {
                clip = DEATH_CLIP;
            } else if (action() != Action.IDLE) {
                clip = switch (action()) {
                    case SLASH -> SLASH_CLIP;
                    case GRAND -> GRAND_CLIP;
                    case GUARD -> GUARD_CLIP;
                    default -> IDLE_CLIP;
                };
            } else if (hurtTime > 0) {
                clip = HURT_CLIP;
            } else {
                double dx = getX() - xo;
                double dz = getZ() - zo;
                double travel = Math.hypot(dx, dz);
                if (onGround() && travel > 0.003 && travel < 0.95) {
                    clip = WALK_CLIP;
                    // The baked one-second stride covers 2.64 blocks at speed 1.
                    speed = Math.clamp(travel * 20.0 / 2.64, 0.25, 2.25);
                } else {
                    clip = IDLE_CLIP;
                }
            }
            state.getController().setAnimationSpeed(speed);
            return state.setAndContinue(clip);
        }));
    }


    public static final int MIN_REST=60, MAX_REST=120, GUARD_REUSE=900, GUARD_DURATION=300;
    public enum Action {
        IDLE(0,0,0,0,0), SLASH(184,206,243,16,40),
        GRAND(244,268,323,36,73), GUARD(138,167,183,20,32);
        public final int first, impact, last, hit, duration;
        Action(int first,int impact,int last,int hit,int duration) {
            this.first=first; this.impact=impact; this.last=last;
            this.hit=hit; this.duration=duration;
        }
        public float frame(float t) {
            if(this==IDLE) return 0;
            t=Mth.clamp(t,0,duration);
            return t<=hit ? first+(impact-first)*t/hit
                    : impact+(last-impact)*(t-hit)/(duration-hit);
        }
    }
    private static final EntityDataAccessor<Integer> MOVE=SynchedEntityData.defineId(IronGiantEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(IronGiantEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FACING=SynchedEntityData.defineId(IronGiantEntity.class,EntityDataSerializers.FLOAT);
    private static final Action[] ACTIONS=Action.values();
    private long nextAction, nextGuard;
    private LivingEntity locked;
    private boolean resolved;

    public IronGiantEntity(EntityType<? extends IronGiantEntity> type,Level level) {
        super(type,level);
        xpReward=45;
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH,250).add(Attributes.ATTACK_DAMAGE,18)
                .add(Attributes.ARMOR,20).add(Attributes.MOVEMENT_SPEED,.19)
                .add(Attributes.FOLLOW_RANGE,32).add(Attributes.KNOCKBACK_RESISTANCE,1)
                .add(Attributes.STEP_HEIGHT,1.1);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MOVE,0); b.define(START,0L); b.define(FACING,0F);
    }
    public Action action() { return ACTIONS[entityData.get(MOVE)]; }
    public float facing() { return entityData.get(FACING); }
    public long elapsed() { return level().getGameTime()-entityData.get(START); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new Battle());
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.75));
        goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,10));
        goalSelector.addGoal(7,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    @Override public int getArmorValue() {
        return super.getArmorValue()+(hasEffect(ModMobEffectsRM.PROTECT)?10:0);
    }
    @Override public boolean hurt(DamageSource source,float amount) {
        if(source.is(KKDamageTypes.LIGHTNING) || source.is(DamageTypes.LIGHTNING_BOLT)) amount*=1.5f;
        return super.hurt(source,amount);
    }
    @Override protected void playStepSound(BlockPos pos,BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP,1.25f,.65f);
    }
    @Override protected void tickDeath() {
        if(++deathTime>=34 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this,(byte)60);
            remove(RemovalReason.KILLED);
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("GiantReady",nextAction); tag.putLong("GiantGuard",nextGuard);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextAction=tag.getLong("GiantReady"); nextGuard=tag.getLong("GiantGuard");
    }
    private boolean eligible(LivingEntity victim) {
        return victim!=null && victim!=this && victim.level()==level() && victim.isAlive()
                && !isAlliedTo(victim) && !victim.isSpectator()
                && !(victim instanceof Player p && p.isCreative());
    }
    private void strike(LivingEntity victim,boolean wide) {
        if(!eligible(victim) || !hasLineOfSight(victim)) return;
        Vec3 delta=victim.position().subtract(position());
        double dist=delta.horizontalDistance();
        if(dist>(wide?6:4) || delta.y>4 || victim.getBoundingBox().maxY<getY()-.5) return;
        Vec3 aim=Vec3.directionFromRotation(0,facing());
        if(aim.dot(delta)<dist*(wide?0:.7071)) return;
        float damage=(float)(getAttributeValue(Attributes.ATTACK_DAMAGE)*(wide?32.0/18:1));
        if(victim.hurt(damageSources().mobAttack(this),damage))
            victim.knockback(wide?1.7:.6,-delta.x,-delta.z);
    }
    private void impact(Action move) {
        ServerLevel world=(ServerLevel)level();
        if(move==Action.GUARD) {
            addEffect(new MobEffectInstance(ModMobEffectsRM.PROTECT,GUARD_DURATION,0));
            addEffect(new MobEffectInstance(ModMobEffectsRM.SHELL,GUARD_DURATION,0));
            world.sendParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getY()+2,getZ(),50,1,1.5,1,0);
            world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,getX(),getY()+2,getZ(),30,1,1,1,.025);
            playSound(SoundEvents.BEACON_ACTIVATE,1,.75f);
            return;
        }
        boolean wide=move==Action.GRAND;
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP,1.6f,wide?.55f:.8f);
        if(wide) {
            for(LivingEntity v:level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(6),
                    e->e==locked || e instanceof Player)) strike(v,true);
            for(int i=-8;i<=8;i++) {
                Vec3 p=position().add(Vec3.directionFromRotation(0,facing()+i*11.25f).scale(4.5));
                world.sendParticles(ParticleTypes.CLOUD,p.x,p.y+.4,p.z,3,.2,.15,.2,.035);
            }
        } else strike(locked,false);
    }
    private final class Battle extends Goal {
        Battle(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){return eligible(getTarget());}
        @Override public boolean canContinueToUse(){return action()!=Action.IDLE || canUse();}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void stop(){
            getNavigation().stop(); locked=null; entityData.set(MOVE,0);
        }
        @Override public void tick(){
            Action active=action();
            if(active!=Action.IDLE) {
                setYRot(facing()); setYBodyRot(facing()); setYHeadRot(facing());
                long age=elapsed();
                if(!resolved && age>=active.hit) {
                    resolved=true;
                    if(age<active.duration) impact(active);
                }
                if(age>=active.duration) { entityData.set(MOVE,0); locked=null; }
                return;
            }
            LivingEntity target=getTarget();
            if(!eligible(target)) return;
            getLookControl().setLookAt(target,30,30);
            if(distanceToSqr(target)>16 || !hasLineOfSight(target)){
                if(tickCount%10==0 || getNavigation().isDone()) getNavigation().moveTo(target,1.1);
                return;
            }
            getNavigation().stop();
            long now=level().getGameTime();
            if(now<nextAction) return;
            boolean guard=now>=nextGuard && !hasEffect(ModMobEffectsRM.PROTECT) && !hasEffect(ModMobEffectsRM.SHELL);
            int roll=random.nextInt(guard?10:9);
            Action chosen=roll<6?Action.SLASH:roll<9?Action.GRAND:Action.GUARD;
            locked=target; resolved=false;
            float yaw=(float)Math.toDegrees(Math.atan2(getZ()-target.getZ(),getX()-target.getX()))+90;
            entityData.set(FACING,yaw); entityData.set(START,now); entityData.set(MOVE,chosen.ordinal());
            nextAction=now+chosen.duration+MIN_REST+random.nextInt(MAX_REST-MIN_REST+1);
            if(chosen==Action.GUARD) nextGuard=now+GUARD_REUSE;
            playSound(SoundEvents.IRON_GOLEM_ATTACK,1,chosen==Action.GRAND?.5f:.85f);
        }
    }
}
