package online.remind.remind.entity.enemies;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class PackEnemyEntity extends Monster implements GeoEntity {

    private static final double BASE_FOLLOW_RANGE = 24.0D;
    private static final double FLYING_SPEED_BONUS = 0.05D;
    private static final double HEAVY_KNOCKBACK_RESISTANCE = 0.65D;
    private static final int MIN_DEATH_TICKS = 20;
    private static final int DEATH_BUFFER_TICKS = 2;

    private static final String CONTROLLER = "body";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("hurt");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final EnemyKind kind;
    private final RawAnimation movementAnimation;
    private boolean attacking = false;

    public PackEnemyEntity(
            EntityType<? extends PackEnemyEntity> type,
            Level level,
            EnemyKind kind
    ) {
        super(type, level);

        this.kind = kind;
        this.movementAnimation = RawAnimation.begin().thenLoop(kind.movement);
        this.xpReward = kind.xp;
    }

    public final EnemyKind kind() {
        return this.kind;
    }

    public static AttributeSupplier.Builder createPackAttributes(EnemyKind kind) {
        AttributeSupplier.Builder builder = Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, kind.hp)
                .add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.ARMOR, kind.armor)
                .add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.FOLLOW_RANGE, BASE_FOLLOW_RANGE);

        if (kind.flying) {
            builder.add(Attributes.FLYING_SPEED, kind.speed + FLYING_SPEED_BONUS);
        }

        if (kind == EnemyKind.BEHEMOTH || kind == EnemyKind.MALBORO) {
            builder.add(Attributes.KNOCKBACK_RESISTANCE, HEAVY_KNOCKBACK_RESISTANCE);
        }

        return builder;
    }

    // Mob may call this while the superclass constructor is active: do not read kind here.
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PackAttackGoal(this));
        this.goalSelector.addGoal(5, this.wanderGoal());
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    protected Goal wanderGoal() {
        return new WaterAvoidingRandomStrollGoal(this, 0.75D);
    }

    void setPackAttacking(boolean attacking) {
        this.attacking = attacking;
    }

    void playAction(String animation) {
        if (!this.level().isClientSide()) {
            this.triggerAnim(CONTROLLER, animation);
        }
    }

    public boolean previewAction(String animation) {
        if (!this.isAlive() || this.level().isClientSide()) {
            return false;
        }

        if ("hurt".equals(animation)) {
            this.playAction(animation);
            return true;
        }

        for (String action : this.kind.actionAnimations) {
            if (action.equals(animation)) {
                this.playAction(animation);
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);

        if (hit && this.isAlive() && !this.attacking) {
            this.playAction("hurt");
        }

        return hit;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.playAction("death");
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;

        int removalTick = Math.max(MIN_DEATH_TICKS, this.kind.deathDuration + DEATH_BUFFER_TICKS);
        if (this.deathTime < removalTick || this.level().isClientSide() || this.isRemoved()) {
            return;
        }

        this.level().broadcastEntityEvent(this, (byte) 60);
        this.remove(RemovalReason.KILLED);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<PackEnemyEntity> controller = new AnimationController<>(
                this,
                CONTROLLER,
                0,
                this::animationPredicate
        );

        controller.triggerableAnim("hurt", HURT);
        controller.triggerableAnim("death", DEATH);

        for (String action : this.kind.actionAnimations) {
            controller.triggerableAnim(action, RawAnimation.begin().thenPlay(action));
        }

        controllers.add(controller);
    }

    private PlayState animationPredicate(AnimationState<PackEnemyEntity> state) {
        if (this.isDeadOrDying()) {
            return state.setAndContinue(DEATH);
        }

        if (state.isMoving()) {
            return state.setAndContinue(this.movementAnimation);
        }

        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
