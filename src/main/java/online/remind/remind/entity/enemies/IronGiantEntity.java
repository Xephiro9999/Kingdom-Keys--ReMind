package online.remind.remind.entity.enemies;

import java.util.EnumSet;
import online.remind.remind.entity.enemies.data.MonsterDefenseLoader;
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
        return this.giantCache;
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


    public static final int MIN_REST = 60;
    public static final int MAX_REST = 120;
    public static final int GUARD_REUSE = 900;
    public static final int GUARD_DURATION = 300;

    private static final int DEATH_TICKS = 34;
    private static final int REPATH_INTERVAL_TICKS = 10;
    private static final int PROTECT_ARMOR = 10;
    private static final float LIGHTNING_MULTIPLIER = 1.5F;
    private static final double SLASH_RANGE = 4.0D;
    private static final double GRAND_SLASH_RANGE = 6.0D;
    private static final double GRAND_SLASH_MULTIPLIER = 32.0D / 18.0D;
    private static final double SLASH_MIN_DOT = 0.7071D;

    public enum Action {
        IDLE(0, 0, 0, 0, 0),
        SLASH(184, 206, 243, 16, 40),
        GRAND(244, 268, 323, 36, 73),
        GUARD(138, 167, 183, 20, 32);

        public final int first;
        public final int impact;
        public final int last;
        public final int hit;
        public final int duration;

        Action(int first, int impact, int last, int hit, int duration) {
            this.first = first;
            this.impact = impact;
            this.last = last;
            this.hit = hit;
            this.duration = duration;
        }

        public float frame(float t) {
            if (this == IDLE) {
                return 0;
            }

            t = Mth.clamp(t, 0, duration);
            if (t <= hit) {
                return first + (impact - first) * t / hit;
            }

            return impact + (last - impact) * (t - hit) / (duration - hit);
        }
    }

    private static final EntityDataAccessor<Integer> MOVE =
            SynchedEntityData.defineId(IronGiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(IronGiantEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FACING =
            SynchedEntityData.defineId(IronGiantEntity.class, EntityDataSerializers.FLOAT);
    private static final Action[] ACTIONS = Action.values();

    private long nextAction;
    private long nextGuard;
    private LivingEntity lockedTarget;
    private boolean impactResolved;

    public IronGiantEntity(EntityType<? extends IronGiantEntity> type, Level level) {
        super(type, level);
        this.xpReward = 45;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 250)
                .add(Attributes.ATTACK_DAMAGE, 18)
                .add(Attributes.ARMOR, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.19D)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.1D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, Action.IDLE.ordinal());
        builder.define(START, 0L);
        builder.define(FACING, 0F);
    }

    public Action action() {
        return ACTIONS[this.entityData.get(MOVE)];
    }

    public float facing() {
        return this.entityData.get(FACING);
    }

    public long elapsed() {
        return this.level().getGameTime() - this.entityData.get(START);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new IronGiantCombatGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.75D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getArmorValue() {
        return super.getArmorValue() + (this.hasEffect(ModMobEffectsRM.PROTECT) ? PROTECT_ARMOR : 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Float factor = MonsterDefenseLoader.override("iron_giant", source);
        if (factor != null) {
            if (MonsterDefenseLoader.absorbOrBlock(this, amount, factor)) return false;
            return super.hurt(source, amount * factor);
        }

        if (source.is(KKDamageTypes.LIGHTNING) || source.is(DamageTypes.LIGHTNING_BOLT)) {
            amount *= LIGHTNING_MULTIPLIER;
        }

        return super.hurt(source, amount);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.25F, 0.65F);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("GiantReady", this.nextAction);
        tag.putLong("GiantGuard", this.nextGuard);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.nextAction = tag.getLong("GiantReady");
        this.nextGuard = tag.getLong("GiantGuard");
    }

    private boolean validTarget(LivingEntity target) {
        return target != null && target != this && target.level() == this.level()
                && target.isAlive() && !this.isAlliedTo(target) && !target.isSpectator()
                && !(target instanceof Player player && player.isCreative());
    }

    private void strike(LivingEntity target, boolean wide) {
        if (!this.validTarget(target) || !this.hasLineOfSight(target)) {
            return;
        }

        Vec3 delta = target.position().subtract(this.position());
        double distance = delta.horizontalDistance();
        double range = wide ? GRAND_SLASH_RANGE : SLASH_RANGE;

        if (distance > range || delta.y > 4 || target.getBoundingBox().maxY < this.getY() - 0.5D) {
            return;
        }

        Vec3 aim = Vec3.directionFromRotation(0, this.facing());
        if (aim.dot(delta) < distance * (wide ? 0 : SLASH_MIN_DOT)) {
            return;
        }

        double attackPower = this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float damage = (float) (attackPower * (wide ? GRAND_SLASH_MULTIPLIER : 1));

        if (target.hurt(this.damageSources().mobAttack(this), damage)) {
            target.knockback(wide ? 1.7D : 0.6D, -delta.x, -delta.z);
        }
    }

    private void applyMightyGuard(ServerLevel world) {
        this.addEffect(new MobEffectInstance(ModMobEffectsRM.PROTECT, GUARD_DURATION, 0));
        this.addEffect(new MobEffectInstance(ModMobEffectsRM.SHELL, GUARD_DURATION, 0));

        world.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 2, getZ(), 50, 1, 1.5, 1, 0);
        world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 2, getZ(), 30, 1, 1, 1, 0.025);
        this.playSound(SoundEvents.BEACON_ACTIVATE, 1, 0.75F);
    }

    private void grandSlash(ServerLevel world) {
        for (LivingEntity target : world.getEntitiesOfClass(
                LivingEntity.class,
                this.getBoundingBox().inflate(GRAND_SLASH_RANGE),
                entity -> entity == this.lockedTarget || entity instanceof Player
        )) {
            this.strike(target, true);
        }

        for (int i = -8; i <= 8; i++) {
            Vec3 direction = Vec3.directionFromRotation(0, this.facing() + i * 11.25F);
            Vec3 point = this.position().add(direction.scale(4.5));
            world.sendParticles(ParticleTypes.CLOUD, point.x, point.y + 0.4, point.z, 3, 0.2, 0.15, 0.2, 0.035);
        }
    }

    private void impact(Action move) {
        ServerLevel world = (ServerLevel) this.level();
        if (move == Action.GUARD) {
            this.applyMightyGuard(world);
            return;
        }

        boolean wide = move == Action.GRAND;
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, wide ? 0.55F : 0.8F);

        if (wide) {
            this.grandSlash(world);
        } else {
            this.strike(this.lockedTarget, false);
        }
    }

    private final class IronGiantCombatGoal extends Goal {

        IronGiantCombatGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return validTarget(getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return action() != Action.IDLE || this.canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
            lockedTarget = null;
            entityData.set(MOVE, Action.IDLE.ordinal());
        }

        @Override
        public void tick() {
            Action active = action();
            if (active != Action.IDLE) {
                this.tickAttack(active);
                return;
            }

            LivingEntity target = getTarget();
            if (!validTarget(target)) {
                return;
            }

            getLookControl().setLookAt(target, 30, 30);
            // Both swings start at melee range. Grand Slash reaches farther on impact.
            if (distanceToSqr(target) > SLASH_RANGE * SLASH_RANGE || !hasLineOfSight(target)) {
                if (tickCount % REPATH_INTERVAL_TICKS == 0 || getNavigation().isDone()) {
                    getNavigation().moveTo(target, 1.1D);
                }
                return;
            }

            getNavigation().stop();
            long now = level().getGameTime();
            if (now >= nextAction) {
                this.startAttack(target, now);
            }
        }

        private Action chooseAttack(long now) {
            boolean canGuard = now >= nextGuard
                    && !hasEffect(ModMobEffectsRM.PROTECT)
                    && !hasEffect(ModMobEffectsRM.SHELL);

            int roll = random.nextInt(canGuard ? 10 : 9);
            if (roll < 6) {
                return Action.SLASH;
            }

            return roll < 9 ? Action.GRAND : Action.GUARD;
        }

        private void startAttack(LivingEntity target, long now) {
            Action chosen = this.chooseAttack(now);
            lockedTarget = target;
            impactResolved = false;

            float yaw = (float) Math.toDegrees(Math.atan2(getZ() - target.getZ(), getX() - target.getX())) + 90;
            entityData.set(FACING, yaw);
            entityData.set(START, now);
            entityData.set(MOVE, chosen.ordinal());

            nextAction = now + chosen.duration + MIN_REST + random.nextInt(MAX_REST - MIN_REST + 1);
            if (chosen == Action.GUARD) {
                nextGuard = now + GUARD_REUSE;
            }

            playSound(SoundEvents.IRON_GOLEM_ATTACK, 1, chosen == Action.GRAND ? 0.5F : 0.85F);
        }

        private void tickAttack(Action active) {
            setYRot(facing());
            setYBodyRot(facing());
            setYHeadRot(facing());

            long age = elapsed();
            if (!impactResolved && age >= active.hit) {
                impactResolved = true;
                if (age < active.duration) {
                    impact(active);
                }
            }

            if (age >= active.duration) {
                entityData.set(MOVE, Action.IDLE.ordinal());
                lockedTarget = null;
            }
        }
    }
}
