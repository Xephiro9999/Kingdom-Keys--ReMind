package online.remind.remind.entity.enemies;

import online.remind.remind.entity.enemies.data.MonsterDefenseLoader;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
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

public class TouchMeEntity extends PackEnemyEntity {
    private static final int MIN_RECOVERY_TICKS = 4 * 20;
    private static final int MAX_RECOVERY_TICKS = 6 * 20;
    private static final int REPATH_INTERVAL_TICKS = 10;
    private static final int DECISION_INTERVAL_TICKS = 20;

    private static final double JAB_RANGE = 3.0;
    private static final double SONG_RANGE = 12.0;

    private static final float JAB_DAMAGE = 1.0F;

    private static final int FROG_DURATION = 8 * 20;
    private static final int SLEEP_DURATION = 5 * 20;

    private static final float SONG_CAST_CHANCE = 0.35F;

    private static final float LIGHTNING_MULTIPLIER = 1.5F;
    private static final float WATER_MULTIPLIER = 0.5F;

    public TouchMeEntity(
            EntityType<? extends TouchMeEntity> type,
            Level level
    ) {
        super(type, level, EnemyKind.TOUCH_ME);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createPackAttributes(EnemyKind.TOUCH_ME);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Float factor = MonsterDefenseLoader.override(kind().id, source);
        if (factor != null) {
            if (MonsterDefenseLoader.absorbOrBlock(this, amount, factor)) return false;
            return super.hurt(source, amount * factor);
        }

        if (source.is(KKDamageTypes.LIGHTNING)) {
            amount *= LIGHTNING_MULTIPLIER;

        } else if (source.is(KKDamageTypes.WATER)) {
            amount *= WATER_MULTIPLIER;
        }

        return super.hurt(source, amount);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.getEffect().equals(ModMobEffectsRM.FROG)) {
            return false;
        }

        return super.canBeAffected(effect);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(
                0,
                new FloatGoal(this)
        );

        this.goalSelector.addGoal(
                1,
                new TouchMeCombatGoal()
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
                        10.0F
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

        FROG_JAB("tongue_attack", 8, 16, 5 * 20),

        FROG_SONG("spellcast", 17, 28, 25 * 20);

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

    private void particles(
            SimpleParticleType particle,
            Vec3 pos,
            int count,
            double spread
    ) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }

        server.sendParticles(
                particle,
                pos.x,
                pos.y,
                pos.z,
                count,
                spread,
                spread,
                spread,
                0.025
        );
    }

    private void magicRing(
            Vec3 center,
            double radius
    ) {
        int points = 20;

        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;

            Vec3 point = center.add(
                    Math.cos(angle) * radius,
                    0.15,
                    Math.sin(angle) * radius
            );

            particles(
                    ParticleTypes.HAPPY_VILLAGER,
                    point,
                    1,
                    0.015
            );
        }
    }

    private void transformationParticles(
            LivingEntity target
    ) {
        Vec3 center = target.position().add(
                0,
                target.getBbHeight() * 0.5,
                0
        );

        particles(
                ParticleTypes.POOF,
                center,
                20,
                0.35
        );

        particles(
                ParticleTypes.HAPPY_VILLAGER,
                center,
                25,
                0.45
        );

        magicRing(target.position(), 0.8);
    }

    private final class TouchMeCombatGoal extends Goal {
        private final EnemyAttackCooldowns<Attack> cooldowns =
                new EnemyAttackCooldowns<>(Attack.class, MIN_RECOVERY_TICKS, MAX_RECOVERY_TICKS);

        private Attack currentAttack;

        private LivingEntity lockedTarget;

        private Vec3 lockedDirection;

        private int attackTick;

        private int nextPathTick;

        private int nextDecisionTick;

        TouchMeCombatGoal() {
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
                this.cooldowns.beginRecovery(tickCount, random);
            }

            currentAttack = null;
            lockedTarget = null;
            lockedDirection = null;

            attackTick = 0;

            setPackAttacking(false);

            getNavigation().stop();
        }

        private boolean ready(Attack attack) {
            return this.cooldowns.isReady(attack, tickCount);
        }

        private Attack chooseAttack(
                LivingEntity target,
                double distance
        ) {
            boolean alreadyFrog =
                    target.hasEffect(ModMobEffectsRM.FROG);

            boolean silenced =
                    hasEffect(ModMobEffectsRM.SILENCE);

            boolean canCastSong =
                    ready(Attack.FROG_SONG)
                            && distance <= SONG_RANGE
                            && !alreadyFrog
                            && !silenced;

            // Frog Song cannot refresh Frog.
            // Frog Jab can reverse an existing transformation.

            if (canCastSong
                    && random.nextFloat() < SONG_CAST_CHANCE) {
                return Attack.FROG_SONG;
            }

            if (distance <= JAB_RANGE
                    && ready(Attack.FROG_JAB)) {
                return Attack.FROG_JAB;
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
                    30F
            );

            double distance = distanceTo(target);

            boolean visible = hasLineOfSight(target);

            // Attack decisions.

            if (visible
                    && this.cooldowns.hasRecovered(tickCount)
                    && tickCount >= nextDecisionTick) {
                // Prevent rolling spell chance every tick.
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

            // Continue approaching during recovery.

            if (distance > JAB_RANGE * 0.75
                    || !visible) {
                if (tickCount >= nextPathTick) {
                    nextPathTick = tickCount + REPATH_INTERVAL_TICKS;

                    getNavigation().moveTo(
                            target,
                            1.15
                    );
                }

            } else {
                getNavigation().stop();
            }
        }

        private void startAttack(
                Attack attack,
                LivingEntity target
        ) {
            currentAttack = attack;

            lockedTarget = target;

            Vec3 difference = target.position()
                    .subtract(position());

            lockedDirection = new Vec3(
                    difference.x,
                    0,
                    difference.z
            ).normalize();

            if (lockedDirection.lengthSqr() < 0.001) {
                lockedDirection = new Vec3(0, 0, 1);
            }

            attackTick = 0;

            this.cooldowns.start(attack, tickCount, attack.cooldown);

            getNavigation().stop();

            setPackAttacking(true);

            playAction(attack.animation);

            switch (attack) {
                case FROG_JAB -> playSound(
                        SoundEvents.FROG_TONGUE,
                        1.0F,
                        0.85F
                );

                case FROG_SONG -> playSound(
                        SoundEvents.FROG_AMBIENT,
                        1.4F,
                        0.65F
                );
            }
        }

        private boolean isSongInterrupted() {
            return currentAttack == Attack.FROG_SONG
                    && attackTick <= currentAttack.impactTick
                    && hasEffect(ModMobEffectsRM.SILENCE);
        }

        private void tickAttack() {
            attackTick++;

            getNavigation().stop();

            getLookControl().setLookAt(
                    getX() + lockedDirection.x * 10,
                    getEyeY(),
                    getZ() + lockedDirection.z * 10,
                    90F,
                    30F
            );

            if (isSongInterrupted()) {
                particles(
                        ParticleTypes.SMOKE,
                        getEyePosition(),
                        8,
                        0.2
                );

                stop();
                return;
            }

            if (attackTick < currentAttack.impactTick) {
                telegraph();
            }

            if (attackTick == currentAttack.impactTick) {
                performAttack();
            }

            if (attackTick >= currentAttack.duration) {
                stop();
            }
        }

        private void telegraph() {
            switch (currentAttack) {
                case FROG_JAB -> {
                    if (attackTick == 5) {
                        particles(
                                ParticleTypes.CRIT,
                                getEyePosition().add(
                                        lockedDirection.scale(0.5)
                                ),
                                4,
                                0.15
                        );
                    }
                }

                case FROG_SONG -> {
                    particles(
                            ParticleTypes.HAPPY_VILLAGER,
                            getEyePosition(),
                            3,
                            0.35
                    );

                    particles(
                            ParticleTypes.ENCHANT,
                            position().add(0, 1, 0),
                            5,
                            0.4
                    );

                    // Musical notes.

                    if (attackTick % 3 == 0) {
                        particles(
                                ParticleTypes.NOTE,
                                getEyePosition().add(
                                        0,
                                        0.35,
                                        0
                                ),
                                1,
                                0.2
                        );
                    }

                    // Croaking melody.

                    if (attackTick == 5) {
                        playSound(
                                SoundEvents.FROG_AMBIENT,
                                1.0F,
                                0.9F
                        );
                    }

                    if (attackTick == 10) {
                        playSound(
                                SoundEvents.FROG_AMBIENT,
                                1.0F,
                                1.15F
                        );
                    }

                    if (attackTick == 15) {
                        playSound(
                                SoundEvents.FROG_AMBIENT,
                                1.0F,
                                1.4F
                        );
                    }

                    if (validTarget(lockedTarget)
                            && attackTick % 4 == 0) {
                        magicRing(
                                lockedTarget.position(),
                                0.8
                        );
                    }
                }
            }
        }

        private void performAttack() {
            switch (currentAttack) {
                case FROG_JAB -> frogJab();

                case FROG_SONG -> frogSong();
            }
        }

        private void frogJab() {
            if (!validTarget(lockedTarget)) return;

            if (!hasLineOfSight(lockedTarget)) return;

            if (distanceTo(lockedTarget) > JAB_RANGE) {
                return;
            }

            Vec3 towardTarget = lockedTarget.position()
                    .subtract(position());

            towardTarget = new Vec3(
                    towardTarget.x,
                    0,
                    towardTarget.z
            ).normalize();

            // Allow the player to dodge sideways.

            if (towardTarget.lengthSqr() > 0.001
                    && towardTarget.dot(lockedDirection) < 0.65) {
                return;
            }

            // Uses KK-scaled attack damage.

            float damage = (float) getAttributeValue(
                    Attributes.ATTACK_DAMAGE
            );

            boolean hit = lockedTarget.hurt(
                    damageSources().mobAttack(
                            TouchMeEntity.this
                    ),
                    damage * JAB_DAMAGE
            );

            if (!hit || !lockedTarget.isAlive()) return;

            playSound(
                    SoundEvents.PLAYER_ATTACK_STRONG,
                    0.8F,
                    1.35F
            );

            particles(
                    ParticleTypes.CRIT,
                    lockedTarget.position().add(
                            0,
                            lockedTarget.getBbHeight() * 0.5,
                            0
                    ),
                    8,
                    0.25
            );

            if (lockedTarget.hasEffect(ModMobEffectsRM.FROG)) {
                // Already a frog.
                // Return the victim to normal.

                boolean removed = lockedTarget.removeEffect(
                        ModMobEffectsRM.FROG
                );

                if (removed) {
                    particles(
                            ParticleTypes.POOF,
                            lockedTarget.position().add(
                                    0,
                                    0.6,
                                    0
                            ),
                            20,
                            0.4
                    );

                    playSound(
                            SoundEvents.FROG_AMBIENT,
                            1.0F,
                            0.7F
                    );
                }

            } else {
                // Transform the victim into a frog.

                boolean applied = lockedTarget.addEffect(
                        new MobEffectInstance(
                                ModMobEffectsRM.FROG,
                                FROG_DURATION,
                                0
                        ),
                        TouchMeEntity.this
                );

                if (applied) {
                    transformationParticles(
                            lockedTarget
                    );

                    playSound(
                            SoundEvents.FROG_AMBIENT,
                            1.2F,
                            1.4F
                    );
                }
            }
        }

        private void frogSong() {
            if (!validTarget(lockedTarget)) return;

            if (!hasLineOfSight(lockedTarget)) return;

            if (distanceTo(lockedTarget) > SONG_RANGE) {
                return;
            }

            if (hasEffect(ModMobEffectsRM.SILENCE)) {
                return;
            }

            // Prevent repeated transformations.

            if (lockedTarget.hasEffect(ModMobEffectsRM.FROG)) {
                return;
            }

            // Apply Frog.

            boolean frogApplied = lockedTarget.addEffect(
                    new MobEffectInstance(
                            ModMobEffectsRM.FROG,
                            FROG_DURATION,
                            0
                    ),
                    TouchMeEntity.this
            );

            // Apply Sleep independently.

            boolean sleepApplied = lockedTarget.addEffect(
                    new MobEffectInstance(
                            ModMobEffectsRM.SLEEP,
                            SLEEP_DURATION,
                            0
                    ),
                    TouchMeEntity.this
            );

            if (!frogApplied && !sleepApplied) {
                return;
            }

            // Transformation effects.

            playSound(
                    SoundEvents.FROG_AMBIENT,
                    1.5F,
                    1.5F
            );

            transformationParticles(
                    lockedTarget
            );

            particles(
                    ParticleTypes.NOTE,
                    lockedTarget.getEyePosition().add(
                            0,
                            0.4,
                            0
                    ),
                    5,
                    0.35
            );

            particles(
                    ParticleTypes.ENCHANT,
                    lockedTarget.position().add(
                            0,
                            0.5,
                            0
                    ),
                    25,
                    0.45
            );

            magicRing(
                    lockedTarget.position(),
                    1.0
            );
        }
    }
}