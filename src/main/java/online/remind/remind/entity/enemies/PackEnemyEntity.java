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
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class PackEnemyEntity extends Monster implements GeoEntity {
    private static final String CONTROLLER = "body";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("hurt");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final EnemyKind kind;
    private final RawAnimation movementAnimation;
    private boolean attacking;

    public PackEnemyEntity(EntityType<? extends PackEnemyEntity> type, Level level, EnemyKind kind) {
        super(type, level);
        this.kind = kind;
        this.movementAnimation = RawAnimation.begin().thenLoop(kind.movement);
        this.xpReward = kind.xp;
    }

    public final EnemyKind kind() {
        return kind;
    }

    public static AttributeSupplier.Builder createPackAttributes(EnemyKind kind) {
        AttributeSupplier.Builder builder = Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, kind.hp)
                .add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.ARMOR, kind.armor)
                .add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.FOLLOW_RANGE, 24.0);
        if (kind.flying) {
            builder.add(Attributes.FLYING_SPEED, kind.speed + .05);
        }
        if (kind == EnemyKind.BEHEMOTH || kind == EnemyKind.MALBORO) {
            builder.add(Attributes.KNOCKBACK_RESISTANCE, .65);
        }
        return builder;
    }

    // Mob may call this while the superclass constructor is active: do not read kind here.
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PackAttackGoal(this));
        this.goalSelector.addGoal(5, wanderGoal());
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    protected Goal wanderGoal() {
        return new WaterAvoidingRandomStrollGoal(this, .75);
    }

    void setPackAttacking(boolean attacking) {
        this.attacking = attacking;
    }

    void playAction(String animation) {
        if (!level().isClientSide()) {
            triggerAnim(CONTROLLER, animation);
        }
    }

    public boolean previewAction(String animation) {
        if (!isAlive() || level().isClientSide()) return false;
        if ("hurt".equals(animation)) {
            playAction(animation);
            return true;
        }
        for (String action : kind.actionAnimations) {
            if (action.equals(animation)) {
                playAction(animation);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !attacking) {
            playAction("hurt");
        }
        return hit;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        playAction("death");
    }

    // These models have authored death animations longer than 20 ticks in some cases.
    @Override
    protected void tickDeath() {
        if (++this.deathTime >= Math.max(20, kind.deathDuration + 2)
                && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // One controller avoids mixing conflicting movement and attack bone poses.
        AnimationController<PackEnemyEntity> controller = new AnimationController<>(this, CONTROLLER, 0,
                state -> {
                    if (isDeadOrDying()) return state.setAndContinue(DEATH);
                    return state.setAndContinue(state.isMoving() ? movementAnimation : IDLE);
                });
        controller.triggerableAnim("hurt", HURT);
        controller.triggerableAnim("death", DEATH);
        for (String action : kind.actionAnimations) {
            controller.triggerableAnim(action, RawAnimation.begin().thenPlay(action));
        }
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
