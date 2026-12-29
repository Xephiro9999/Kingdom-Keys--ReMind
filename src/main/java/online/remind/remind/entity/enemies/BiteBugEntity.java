package online.remind.remind.entity.enemies;

import online.remind.remind.entity.enemies.data.MonsterDefenseLoader;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.remind.remind.effect.ModMobEffectsRM;

import java.util.EnumSet;

public class BiteBugEntity extends PackFlyingEnemyEntity {
    private static final int MIN_RECOVERY_TICKS = 4 * 20;
    private static final int MAX_RECOVERY_TICKS = 6 * 20;
    private static final int MOVEMENT_INTERVAL_TICKS = 10;
    private static final int DECISION_INTERVAL_TICKS = 10;
    private static final int DIVE_LAUNCH_TICK = 5;

    private static final double BITE_RANGE = 3.0;
    private static final double NEEDLE_RANGE = 6.0;
    private static final double FART_RANGE = 4.0;

    private static final float BITE_DAMAGE = 1.0F;
    private static final float NEEDLE_DAMAGE = 0.75F;
    private static final float FART_DAMAGE = 0.25F;

    private static final int POISON_DURATION = 8 * 20;
    private static final int NAUSEA_DURATION = 6 * 20;
    private static final int WEAKNESS_DURATION = 8 * 20;

    private static final float ICE_MULTIPLIER = 1.5F;
    private static final float WIND_MULTIPLIER = 1.5F;

    private static final float NEEDLE_CHANCE = 0.40F;
    private static final float FART_CHANCE = 0.25F;

    public BiteBugEntity(
            EntityType<? extends BiteBugEntity> type,
            Level level
    ) {
        super(type, level, EnemyKind.BITE_BUG);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createPackAttributes(EnemyKind.BITE_BUG);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Float factor = MonsterDefenseLoader.override(kind().id, source);
        if (factor != null) {
            if (MonsterDefenseLoader.absorbOrBlock(this, amount, factor)) return false;
            return super.hurt(source, amount * factor);
        }

        if (source.is(KKDamageTypes.ICE)) {
            amount *= ICE_MULTIPLIER;

        } else if (source.is(KKDamageTypes.AIR)) {
            amount *= WIND_MULTIPLIER;
        }

        return super.hurt(source, amount);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(
                1,
                new BiteBugCombatGoal()
        );

        this.goalSelector.addGoal(
                5,
                wanderGoal()
        );

        this.goalSelector.addGoal(
                6,
                new LookAtPlayerGoal(
                        this,
                        Player.class,
                        10F
                )
        );

        this.goalSelector.addGoal(
                7,
                new RandomLookAroundGoal(this)
        );

        this.targetSelector.addGoal(
                1,
                new HurtByTargetGoal(this)
        );

        this.targetSelector.addGoal(
                2,
                new NearestAttackableTargetGoal<>(
                        this,
                        Player.class,
                        true
                )
        );
    }

    private enum Attack {
        // Animation, impact tick, duration, cooldown

        BITE("bite", 7, 13, 5 * 20),

        POISON_NEEDLE("dive", 11, 19, 12 * 20),

        FART("bite", 7, 13, 20 * 20);

        private final String animation;
        private final int impactTick;
        private final int duration;
        private final int cooldown;

        Attack(
                String animation,
                int impactTick,
                int duration,
                int cooldown
        ) {
            this.animation = animation;
            this.impactTick = impactTick;
            this.duration = duration;
            this.cooldown = cooldown;
        }
    }

    private boolean validTarget(LivingEntity target) {
        return target != null
                && target != this
                && target.isAlive()
                && target.level() == level()
                && !target.isSpectator()
                && !isAlliedTo(target)
                && !(target instanceof Player player
                && player.isCreative());
    }

    private boolean dealDamage(
            LivingEntity target,
            float multiplier
    ) {
        if (!validTarget(target)) return false;

        float damage = (float) getAttributeValue(
                Attributes.ATTACK_DAMAGE
        );

        return target.hurt(
                damageSources().mobAttack(this),
                damage * multiplier
        );
    }

    private void particles(
            SimpleParticleType particle,
            Vec3 position,
            int count,
            double spread
    ) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }

        server.sendParticles(
                particle,
                position.x,
                position.y,
                position.z,
                count,
                spread,
                spread,
                spread,
                0.025
        );
    }

    private final class BiteBugCombatGoal extends Goal {
        private final EnemyAttackCooldowns<Attack> cooldowns =
                new EnemyAttackCooldowns<>(Attack.class, MIN_RECOVERY_TICKS, MAX_RECOVERY_TICKS);

        private Attack currentAttack;
        private Attack lastAttack;

        private LivingEntity lockedTarget;

        private Vec3 lockedDirection;
        private Vec3 lockedPosition;

        private int attackTick;
        private int nextMovementTick;
        private int nextDecisionTick;

        private int strafeDirection = 1;

        BiteBugCombatGoal() {
            setFlags(
                    EnumSet.of(
                            Flag.MOVE,
                            Flag.LOOK
                    )
            );
        }

        @Override
        public boolean canUse() {
            return validTarget(getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return currentAttack != null || canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            if (currentAttack != null) {
                lastAttack = currentAttack;

                this.cooldowns.beginRecovery(tickCount, random);
            }

            currentAttack = null;
            lockedTarget = null;
            lockedDirection = null;
            lockedPosition = null;

            attackTick = 0;

            setPackAttacking(false);

            getNavigation().stop();
        }

        private boolean ready(Attack attack) {
            return this.cooldowns.isReady(attack, tickCount);
        }

        private void combatMovement(
                LivingEntity target,
                boolean visible
        ) {
            if (tickCount < nextMovementTick) {
                return;
            }

            nextMovementTick = tickCount + MOVEMENT_INTERVAL_TICKS;

            Vec3 difference = position().subtract(
                    target.position()
            );

            Vec3 away = new Vec3(
                    difference.x,
                    0,
                    difference.z
            );

            double distance = away.length();

            if (distance < 0.001) {
                away = new Vec3(1, 0, 0);

            } else {
                away = away.normalize();
            }

            if (random.nextFloat() < 0.30F) {
                strafeDirection *= -1;
            }

            Vec3 sideways = new Vec3(
                    -away.z,
                    0,
                    away.x
            ).scale(strafeDirection);

            Vec3 destination;

            double height;

            // Approach when ready to attack.

            if (!visible
                    || this.cooldowns.hasRecovered(tickCount)
                    || distance > 6.0) {
                destination = target.position()
                        .add(away.scale(1.5));

                height = target.getY() + 1.0;

            } else {
                // Circle the victim during recovery.

                destination = target.position()
                        .add(away.scale(3.0))
                        .add(sideways.scale(2.0));

                height = target.getY()
                        + 1.5
                        + random.nextDouble();
            }

            getNavigation().moveTo(
                    destination.x,
                    height,
                    destination.z,
                    1.15
            );
        }

        private Attack chooseAttack(
                LivingEntity target,
                double distance
        ) {
            boolean canPoison =
                    ready(Attack.POISON_NEEDLE)
                            && distance <= NEEDLE_RANGE
                            && !target.hasEffect(MobEffects.POISON);

            boolean canFart =
                    ready(Attack.FART)
                            && distance <= FART_RANGE
                            && !target.hasEffect(MobEffects.WEAKNESS);

            if (canFart
                    && random.nextFloat() < FART_CHANCE) {
                return Attack.FART;
            }

            if (canPoison
                    && random.nextFloat() < NEEDLE_CHANCE) {
                return Attack.POISON_NEEDLE;
            }

            if (distance <= BITE_RANGE
                    && ready(Attack.BITE)
                    && lastAttack != Attack.BITE) {
                return Attack.BITE;
            }

            if (canPoison) {
                return Attack.POISON_NEEDLE;
            }

            if (distance <= BITE_RANGE
                    && ready(Attack.BITE)) {
                return Attack.BITE;
            }

            return null;
        }

        @Override
        public void tick() {
            if (level().isClientSide() || !isAlive()) {
                return;
            }

            if (currentAttack != null) {
                tickAttack();
                return;
            }

            LivingEntity target = getTarget();

            if (!validTarget(target)) return;

            getLookControl().setLookAt(
                    target,
                    45F,
                    45F
            );

            double distance = distanceTo(target);

            boolean visible = hasLineOfSight(target);

            if (visible
                    && this.cooldowns.hasRecovered(tickCount)
                    && tickCount >= nextDecisionTick) {
                nextDecisionTick = tickCount + DECISION_INTERVAL_TICKS;

                Attack chosen = chooseAttack(
                        target,
                        distance
                );

                if (chosen != null) {
                    startAttack(chosen, target);
                    return;
                }
            }

            combatMovement(target, visible);
        }

        private void startAttack(
                Attack attack,
                LivingEntity target
        ) {
            currentAttack = attack;

            lockedTarget = target;

            lockedPosition = target.position().add(
                    0,
                    target.getBbHeight() * 0.55,
                    0
            );

            lockedDirection = lockedPosition.subtract(
                    position()
            ).normalize();

            attackTick = 0;

            this.cooldowns.start(attack, tickCount, attack.cooldown);

            getNavigation().stop();

            setDeltaMovement(
                    getDeltaMovement().scale(0.2)
            );

            setPackAttacking(true);

            playAction(attack.animation);

            switch (attack) {
                case BITE -> playSound(
                        SoundEvents.BEE_STING,
                        0.7F,
                        1.4F
                );

                case POISON_NEEDLE -> playSound(
                        SoundEvents.BEE_LOOP_AGGRESSIVE,
                        0.8F,
                        1.5F
                );

                case FART -> playSound(
                        SoundEvents.SLIME_SQUISH_SMALL,
                        0.7F,
                        0.5F
                );
            }
        }

        private void tickAttack() {
            attackTick++;

            getNavigation().stop();

            getLookControl().setLookAt(
                    lockedPosition.x,
                    lockedPosition.y,
                    lockedPosition.z,
                    90F,
                    90F
            );

            if (attackTick < currentAttack.impactTick) {
                telegraph();
            }

            if (currentAttack == Attack.POISON_NEEDLE && attackTick == DIVE_LAUNCH_TICK) {
                launchDive();
            }

            if (attackTick == currentAttack.impactTick) {
                performAttack();
            }

            if (currentAttack == Attack.POISON_NEEDLE && attackTick > currentAttack.impactTick) {
                setDeltaMovement(getDeltaMovement().scale(0.65));
            }

            if (attackTick >= currentAttack.duration) {
                stop();
            }
        }

        private void telegraph() {
            switch (currentAttack) {
                case BITE -> {
                    if (attackTick == 4) {
                        particles(
                                ParticleTypes.CRIT,
                                getEyePosition(),
                                4,
                                0.1
                        );
                    }
                }

                case POISON_NEEDLE -> {
                    particles(
                            ParticleTypes.SNEEZE,
                            position().add(0, 0.6, 0),
                            2,
                            0.15
                    );

                    if (attackTick == 4) {
                        particles(
                                ParticleTypes.CLOUD,
                                position(),
                                6,
                                0.2
                        );
                    }
                }

                case FART -> {
                    particles(
                            ParticleTypes.SNEEZE,
                            position().add(0, 0.3, 0),
                            3,
                            0.25
                    );
                }
            }
        }

        private void performAttack() {
            switch (currentAttack) {
                case BITE -> bite();

                case POISON_NEEDLE -> poisonNeedle();

                case FART -> fart();
            }
        }

        private void bite() {
            if (!validTarget(lockedTarget)) return;

            if (!hasLineOfSight(lockedTarget)) return;

            if (distanceTo(lockedTarget) > BITE_RANGE) {
                return;
            }

            Vec3 direction = lockedTarget.position()
                    .add(
                            0,
                            lockedTarget.getBbHeight() * 0.55,
                            0
                    )
                    .subtract(position())
                    .normalize();

            if (direction.dot(lockedDirection) < 0.5) {
                return;
            }

            boolean hit = dealDamage(
                    lockedTarget,
                    BITE_DAMAGE
            );

            if (!hit) return;

            playSound(
                    SoundEvents.BEE_STING,
                    0.8F,
                    1.15F
            );

            particles(
                    ParticleTypes.CRIT,
                    lockedTarget.position().add(
                            0,
                            1,
                            0
                    ),
                    6,
                    0.2
            );
        }

        private void launchDive() {
            Vec3 difference = lockedPosition.subtract(
                    position()
            );

            double distance = difference.length();

            if (distance < 0.01) return;

            double speed = Math.min(
                    1.15,
                    distance / 5.5
            );

            Vec3 velocity = difference.normalize()
                    .scale(speed);

            setDeltaMovement(velocity);

            hasImpulse = true;
        }

        private void poisonNeedle() {
            if (!validTarget(lockedTarget)) return;

            if (!hasLineOfSight(lockedTarget)) return;

            // The bug must actually reach its victim.

            if (distanceTo(lockedTarget) > 2.5) {
                return;
            }

            boolean hit = dealDamage(
                    lockedTarget,
                    NEEDLE_DAMAGE
            );

            if (!hit || !lockedTarget.isAlive()) {
                return;
            }

            if (!lockedTarget.hasEffect(MobEffects.POISON)) {
                lockedTarget.addEffect(
                        new MobEffectInstance(
                                MobEffects.POISON,
                                POISON_DURATION,
                                0
                        ),
                        BiteBugEntity.this
                );
            }

            playSound(
                    SoundEvents.BEE_STING,
                    1.0F,
                    0.8F
            );

            particles(
                    ParticleTypes.SNEEZE,
                    lockedTarget.position().add(
                            0,
                            1,
                            0
                    ),
                    18,
                    0.35
            );
        }

        private void fart() {
            playSound(
                    SoundEvents.SLIME_SQUISH,
                    1.2F,
                    0.5F
            );

            particles(
                    ParticleTypes.SNEEZE,
                    position().add(0, 0.5, 0),
                    35,
                    0.65
            );

            particles(
                    ParticleTypes.CLOUD,
                    position().add(0, 0.5, 0),
                    10,
                    0.45
            );

            if (!validTarget(lockedTarget)) return;

            if (!hasLineOfSight(lockedTarget)) return;

            if (distanceTo(lockedTarget) > FART_RANGE) {
                return;
            }

            boolean hit = dealDamage(
                    lockedTarget,
                    FART_DAMAGE
            );

            if (!hit || !lockedTarget.isAlive()) {
                return;
            }

            lockedTarget.addEffect(
                    new MobEffectInstance(
                            MobEffects.CONFUSION,
                            NAUSEA_DURATION,
                            0
                    ),
                    BiteBugEntity.this
            );

            lockedTarget.addEffect(
                    new MobEffectInstance(
                            MobEffects.WEAKNESS,
                            WEAKNESS_DURATION,
                            0
                    ),
                    BiteBugEntity.this
            );

            particles(
                    ParticleTypes.ANGRY_VILLAGER,
                    lockedTarget.getEyePosition(),
                    5,
                    0.3
            );
        }
    }
}