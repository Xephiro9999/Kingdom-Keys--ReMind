package online.remind.remind.entity.enemies;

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

import java.util.EnumMap;
import java.util.EnumSet;

public class BiteBugEntity extends PackFlyingEnemyEntity {

    // ==========================================
    // COMBAT CONFIGURATION
    // ==========================================

    private static final int MIN_GLOBAL_CD = 4 * 20;
    private static final int MAX_GLOBAL_CD = 6 * 20;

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

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BiteBugEntity(
            EntityType<? extends BiteBugEntity> type,
            Level level
    ) {
        super(type, level, EnemyKind.BITE_BUG);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createPackAttributes(EnemyKind.BITE_BUG);
    }

    // ==========================================
    // ELEMENTAL WEAKNESSES
    // ==========================================

    @Override
    public boolean hurt(DamageSource source, float amount) {

        if (source.is(KKDamageTypes.ICE)) {

            amount *= ICE_MULTIPLIER;

        } else if (source.is(KKDamageTypes.AIR)) {

            amount *= WIND_MULTIPLIER;
        }

        return super.hurt(source, amount);
    }

    // ==========================================
    // AI GOALS
    // ==========================================

    @Override
    protected void registerGoals() {

        goalSelector.addGoal(
                1,
                new BiteBugCombatGoal()
        );

        goalSelector.addGoal(
                5,
                wanderGoal()
        );

        goalSelector.addGoal(
                6,
                new LookAtPlayerGoal(
                        this,
                        Player.class,
                        10F
                )
        );

        goalSelector.addGoal(
                7,
                new RandomLookAroundGoal(this)
        );

        targetSelector.addGoal(
                1,
                new HurtByTargetGoal(this)
        );

        targetSelector.addGoal(
                2,
                new NearestAttackableTargetGoal<>(
                        this,
                        Player.class,
                        true
                )
        );
    }

    // ==========================================
    // ATTACK DEFINITIONS
    // ==========================================

    private enum Attack {

        // Animation, impact tick, duration, cooldown

        BITE(
                "bite",
                7,
                13,
                5 * 20
        ),

        POISON_NEEDLE(
                "dive",
                11,
                19,
                12 * 20
        ),

        FART(
                "bite",
                7,
                13,
                20 * 20
        );

        final String animation;
        final int impactTick;
        final int duration;
        final int cooldown;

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

    // ==========================================
    // TARGET VALIDATION
    // ==========================================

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

    // ==========================================
    // DAMAGE
    // ==========================================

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

    // ==========================================
    // PARTICLES
    // ==========================================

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

    // ==========================================
    // COMBAT AI
    // ==========================================

    private final class BiteBugCombatGoal extends Goal {

        private final EnumMap<Attack, Integer> cooldowns =
                new EnumMap<>(Attack.class);

        private Attack currentAttack;
        private Attack lastAttack;

        private LivingEntity lockedTarget;

        private Vec3 lockedDirection;
        private Vec3 lockedPosition;

        private int attackTick;
        private int nextAttackTick;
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

        // ==========================================
        // GLOBAL COOLDOWN
        // ==========================================

        @Override
        public void stop() {

            if (currentAttack != null) {

                lastAttack = currentAttack;

                nextAttackTick = tickCount
                        + MIN_GLOBAL_CD
                        + random.nextInt(
                        MAX_GLOBAL_CD - MIN_GLOBAL_CD + 1
                );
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

            return tickCount >= cooldowns.getOrDefault(
                    attack,
                    0
            );
        }

        // ==========================================
        // FLYING MOVEMENT
        // ==========================================

        private void combatMovement(
                LivingEntity target,
                boolean visible
        ) {

            if (tickCount < nextMovementTick) {
                return;
            }

            nextMovementTick = tickCount + 10;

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
                    || tickCount >= nextAttackTick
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

        // ==========================================
        // ATTACK SELECTION
        // ==========================================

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

        // ==========================================
        // MAIN COMBAT TICK
        // ==========================================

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
                    && tickCount >= nextAttackTick
                    && tickCount >= nextDecisionTick) {

                nextDecisionTick = tickCount + 10;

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

        // ==========================================
        // START ATTACK
        // ==========================================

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

            cooldowns.put(
                    attack,
                    tickCount + attack.cooldown
            );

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

        // ==========================================
        // ATTACK TICK
        // ==========================================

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

            // Begin the diving attack.

            if (currentAttack == Attack.POISON_NEEDLE
                    && attackTick == 5) {

                launchDive();
            }

            if (attackTick == currentAttack.impactTick) {

                performAttack();
            }

            // Slow down after the dive.

            if (currentAttack == Attack.POISON_NEEDLE
                    && attackTick > currentAttack.impactTick) {

                setDeltaMovement(
                        getDeltaMovement().scale(0.65)
                );
            }

            if (attackTick >= currentAttack.duration) {

                stop();
            }
        }

        // ==========================================
        // ATTACK TELEGRAPHS
        // ==========================================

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

        // ==========================================
        // ATTACK EXECUTION
        // ==========================================

        private void performAttack() {

            switch (currentAttack) {

                case BITE -> bite();

                case POISON_NEEDLE -> poisonNeedle();

                case FART -> fart();
            }
        }

        // ==========================================
        // BITE
        // ==========================================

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

        // ==========================================
        // POISON NEEDLE DIVE
        // ==========================================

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

        // ==========================================
        // FART
        // ==========================================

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