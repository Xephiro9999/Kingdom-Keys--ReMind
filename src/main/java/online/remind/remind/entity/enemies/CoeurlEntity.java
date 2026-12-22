package online.remind.remind.entity.enemies;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.kingdomkeys.kingdomkeys.effects.ModMobEffects;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;

public class CoeurlEntity extends PackEnemyEntity {

    // =========================
    // COMBAT CONFIGURATION
    // =========================

    private static final int MIN_GLOBAL_CD = 3 * 20;
    private static final int MAX_GLOBAL_CD = 5 * 20;

    private static final double CLAW_RANGE = 3.8;
    private static final double POUNCE_RANGE = 10.0;
    private static final double BLASTER_RANGE = 18.0;
    private static final double CHARGE_RADIUS = 5.5;
    private static final double THUNDER_RANGE = 16.0;
    private static final double THUNDER_RADIUS = 2.5;

    private static final int PARALYSIS_DURATION = 3 * 20;

    private static final float CLAW_DAMAGE = 1.0F;
    private static final float POUNCE_DAMAGE = 1.35F;
    private static final float CHARGE_DAMAGE = 1.25F;
    private static final float THUNDER_DAMAGE = 1.15F;

    public CoeurlEntity(
            EntityType<? extends CoeurlEntity> type,
            Level level
    ) {
        super(type, level, EnemyKind.COEURL);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createPackAttributes(EnemyKind.COEURL);
    }

    // =========================
    // ELEMENTAL RESISTANCES
    // =========================

    @Override
    public boolean hurt(DamageSource source, float amount) {

        if (source.is(KKDamageTypes.LIGHTNING)
                || source.is(DamageTypeTags.IS_LIGHTNING)) {

            amount *= 0.5F;

        } else if (source.is(KKDamageTypes.ICE)) {

            amount *= 1.5F;
        }

        return super.hurt(source, amount);
    }

    // =========================
    // AI GOALS
    // =========================

    @Override
    protected void registerGoals() {

        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CoeurlCombatGoal());
        goalSelector.addGoal(5, wanderGoal());

        goalSelector.addGoal(
                6,
                new LookAtPlayerGoal(this, Player.class, 10.0F)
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

    // =========================
    // ATTACK DEFINITIONS
    // =========================

    private enum Attack {

        // Animation, impact tick, duration, cooldown

        CLAW("claw_swipe", 9, 16, 5 * 20),

        POUNCE("pounce", 13, 21, 10 * 20),

        BLASTER("thunder_charge", 21, 32, 25 * 20),

        THUNDER_CHARGE("thunder_charge", 21, 32, 15 * 20),

        THUNDER("thunder_charge", 21, 32, 12 * 20);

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

    // =========================
    // TARGET VALIDATION
    // =========================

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

    private List<LivingEntity> nearbyTargets(
            Vec3 center,
            double radius
    ) {
        return level().getEntitiesOfClass(
                LivingEntity.class,
                new AABB(center, center).inflate(radius),
                entity -> validTarget(entity)
                        && (entity instanceof Player
                        || entity == getTarget())
                        && entity.position().distanceToSqr(center)
                        <= radius * radius
                        && hasLineOfSight(entity)
        );
    }

    private float attackPower() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private void dealPhysicalDamage(
            LivingEntity target,
            float multiplier,
            double knockback
    ) {
        if (!validTarget(target)) return;

        if (target.hurt(
                damageSources().mobAttack(this),
                attackPower() * multiplier
        )) {
            target.knockback(
                    knockback,
                    getX() - target.getX(),
                    getZ() - target.getZ()
            );
        }
    }

    private void dealThunderDamage(
            LivingEntity target,
            float multiplier
    ) {
        if (!validTarget(target)) return;

        target.hurt(
                KKDamageTypes.getElementalDamage(
                        KKDamageTypes.LIGHTNING,
                        this,
                        this
                ),
                attackPower() * multiplier
        );
    }

    // =========================
    // VISUAL EFFECTS
    // =========================

    private void particles(
            SimpleParticleType particle,
            Vec3 position,
            int count,
            double spread
    ) {
        if (!(level() instanceof ServerLevel server)) return;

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

    private void particleRing(
            Vec3 center,
            double radius,
            SimpleParticleType particle
    ) {
        int points = 32;

        for (int i = 0; i < points; i++) {

            double angle = Math.PI * 2 * i / points;

            Vec3 point = center.add(
                    Math.cos(angle) * radius,
                    0.15,
                    Math.sin(angle) * radius
            );

            particles(particle, point, 1, 0);
        }
    }

    private void particleLine(
            Vec3 start,
            Vec3 end,
            SimpleParticleType particle,
            double spacing
    ) {
        Vec3 difference = end.subtract(start);

        double length = difference.length();

        if (length < 0.001) return;

        Vec3 direction = difference.normalize();

        for (double i = 0; i <= length; i += spacing) {

            particles(
                    particle,
                    start.add(direction.scale(i)),
                    1,
                    0.025
            );
        }
    }

    private Vec3 beamEnd(Vec3 origin, Vec3 direction) {

        Vec3 end = origin.add(
                direction.scale(BLASTER_RANGE)
        );

        BlockHitResult hit = level().clip(
                new ClipContext(
                        origin,
                        end,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        this
                )
        );

        return hit.getType() == HitResult.Type.MISS
                ? end
                : hit.getLocation();
    }

    // =========================
    // COMBAT AI
    // =========================

    private final class CoeurlCombatGoal extends Goal {

        private final EnumMap<Attack, Integer> cooldowns =
                new EnumMap<>(Attack.class);

        private Attack currentAttack;
        private Attack lastAttack;

        private LivingEntity lockedTarget;

        private Vec3 lockedPosition;
        private Vec3 lockedDirection;
        private Vec3 lockedBeamDirection;

        private int attackTick;
        private int nextAttackTick;
        private int nextPathTick;

        CoeurlCombatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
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

                nextAttackTick = tickCount
                        + MIN_GLOBAL_CD
                        + random.nextInt(
                        MAX_GLOBAL_CD - MIN_GLOBAL_CD + 1
                );
            }

            currentAttack = null;
            lockedTarget = null;
            attackTick = 0;

            setPackAttacking(false);
            getNavigation().stop();
        }

        private boolean ready(Attack attack) {
            return tickCount >= cooldowns.getOrDefault(attack, 0);
        }

        // =========================
        // ATTACK SELECTION
        // =========================

        private Attack chooseAttack(double distance) {

            // Punish groups surrounding Coeurl.
            if (distance <= CHARGE_RADIUS
                    && ready(Attack.THUNDER_CHARGE)
                    && nearbyTargets(position(), CHARGE_RADIUS).size() >= 2) {

                return Attack.THUNDER_CHARGE;
            }

            // Close the distance with a leap.
            if (distance >= 4.0
                    && distance <= POUNCE_RANGE
                    && onGround()
                    && ready(Attack.POUNCE)
                    && lastAttack != Attack.POUNCE
                    && random.nextFloat() < 0.65F) {

                return Attack.POUNCE;
            }

            // Ranged paralysis beam.
            if (distance >= 3.0
                    && distance <= BLASTER_RANGE
                    && ready(Attack.BLASTER)
                    && random.nextFloat() < 0.35F) {

                return Attack.BLASTER;
            }

            // Close-range electrical discharge.
            if (distance <= CHARGE_RADIUS
                    && ready(Attack.THUNDER_CHARGE)
                    && random.nextFloat() < 0.40F) {

                return Attack.THUNDER_CHARGE;
            }

            // Standard melee attack.
            if (distance <= CLAW_RANGE
                    && ready(Attack.CLAW)
                    && lastAttack != Attack.CLAW) {

                return Attack.CLAW;
            }

            // Ranged lightning.
            if (distance <= THUNDER_RANGE
                    && ready(Attack.THUNDER)) {

                return Attack.THUNDER;
            }

            // Fallback attacks.
            if (distance <= CLAW_RANGE
                    && ready(Attack.CLAW)) {

                return Attack.CLAW;
            }

            if (distance >= 4.0
                    && distance <= POUNCE_RANGE
                    && onGround()
                    && ready(Attack.POUNCE)) {

                return Attack.POUNCE;
            }

            if (distance <= CHARGE_RADIUS
                    && ready(Attack.THUNDER_CHARGE)) {

                return Attack.THUNDER_CHARGE;
            }

            if (distance >= 3.0
                    && distance <= BLASTER_RANGE
                    && ready(Attack.BLASTER)) {

                return Attack.BLASTER;
            }

            return null;
        }

        @Override
        public void tick() {

            if (level().isClientSide() || !isAlive()) return;

            if (currentAttack != null) {
                tickAttack();
                return;
            }

            LivingEntity target = getTarget();

            if (!validTarget(target)) return;

            getLookControl().setLookAt(target, 45F, 30F);

            double distance = distanceTo(target);

            boolean visible = hasLineOfSight(target);

            if (visible && tickCount >= nextAttackTick) {

                Attack chosen = chooseAttack(distance);

                if (chosen != null) {
                    startAttack(chosen, target);
                    return;
                }
            }

            // Continue pursuing during recovery.
            if (distance > 2.5 || !visible) {

                if (tickCount >= nextPathTick) {

                    nextPathTick = tickCount + 8;

                    getNavigation().moveTo(target, 1.25);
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
            lockedPosition = target.position();

            Vec3 offset = lockedPosition.subtract(position());

            lockedDirection = new Vec3(
                    offset.x,
                    0,
                    offset.z
            ).normalize();

            if (lockedDirection.lengthSqr() < 0.001) {
                lockedDirection = new Vec3(0, 0, 1);
            }

            lockedBeamDirection = target.position()
                    .add(0, target.getBbHeight() * 0.55, 0)
                    .subtract(getEyePosition())
                    .normalize();

            attackTick = 0;

            cooldowns.put(
                    attack,
                    tickCount + attack.cooldown
            );

            getNavigation().stop();

            setPackAttacking(true);

            playAction(attack.animation);

            switch (attack) {

                case CLAW ->
                        playSound(
                                SoundEvents.CAT_HISS,
                                1.0F,
                                0.65F
                        );

                case POUNCE ->
                        playSound(
                                SoundEvents.CAT_HISS,
                                1.3F,
                                0.45F
                        );

                case BLASTER, THUNDER_CHARGE, THUNDER ->
                        playSound(
                                SoundEvents.BEACON_POWER_SELECT,
                                1.0F,
                                1.4F
                        );
            }
        }

        private void tickAttack() {

            attackTick++;

            getLookControl().setLookAt(
                    getX() + lockedDirection.x * 10,
                    getEyeY(),
                    getZ() + lockedDirection.z * 10,
                    90F,
                    30F
            );

            if (attackTick < currentAttack.impactTick) {
                telegraph();
            }

            // Launch during the pounce animation.
            if (currentAttack == Attack.POUNCE
                    && attackTick == 5) {

                launchPounce();
            }

            if (attackTick == currentAttack.impactTick) {
                performAttack();
            }

            if (attackTick >= currentAttack.duration) {
                stop();
            }
        }

        // =========================
        // ATTACK TELEGRAPHS
        // =========================

        private void telegraph() {

            switch (currentAttack) {

                case CLAW -> {
                    if (attackTick == 5) {

                        particles(
                                ParticleTypes.CRIT,
                                getEyePosition().add(lockedDirection),
                                6,
                                0.2
                        );
                    }
                }

                case POUNCE -> {

                    if (attackTick <= 5) {
                        particles(
                                ParticleTypes.CLOUD,
                                position(),
                                3,
                                0.25
                        );
                    }
                }

                case BLASTER -> {

                    particles(
                            ParticleTypes.END_ROD,
                            getEyePosition(),
                            3,
                            0.18
                    );

                    if (attackTick % 4 == 0) {

                        Vec3 origin = getEyePosition();

                        particleLine(
                                origin,
                                beamEnd(origin, lockedBeamDirection),
                                ParticleTypes.END_ROD,
                                0.8
                        );
                    }
                }

                case THUNDER_CHARGE -> {

                    particles(
                            ParticleTypes.ELECTRIC_SPARK,
                            position().add(0, 0.8, 0),
                            8,
                            0.65
                    );

                    if (attackTick % 4 == 0) {

                        particleRing(
                                position(),
                                CHARGE_RADIUS,
                                ParticleTypes.ELECTRIC_SPARK
                        );
                    }
                }

                case THUNDER -> {

                    if (attackTick % 4 == 0) {

                        particleRing(
                                lockedPosition,
                                THUNDER_RADIUS,
                                ParticleTypes.ELECTRIC_SPARK
                        );
                    }

                    particles(
                            ParticleTypes.ELECTRIC_SPARK,
                            lockedPosition.add(0, 4, 0),
                            5,
                            0.5
                    );
                }
            }
        }

        // =========================
        // ATTACK EXECUTION
        // =========================

        private void performAttack() {

            switch (currentAttack) {

                case CLAW -> clawSwipe();

                case POUNCE -> pounceImpact();

                case BLASTER -> blaster();

                case THUNDER_CHARGE -> thunderCharge();

                case THUNDER -> thunder();
            }
        }

        // =========================
        // CLAW SWIPE
        // =========================

        private void clawSwipe() {

            playSound(
                    SoundEvents.PLAYER_ATTACK_SWEEP,
                    1.0F,
                    1.1F
            );

            particles(
                    ParticleTypes.SWEEP_ATTACK,
                    getEyePosition().add(lockedDirection),
                    1,
                    0
            );

            for (LivingEntity target :
                    nearbyTargets(position(), CLAW_RANGE)) {

                Vec3 direction = target.position()
                        .subtract(position());

                direction = new Vec3(
                        direction.x,
                        0,
                        direction.z
                ).normalize();

                // 120-degree frontal swipe.
                if (direction.dot(lockedDirection) >= 0.5) {

                    dealPhysicalDamage(
                            target,
                            CLAW_DAMAGE,
                            0.35
                    );
                }
            }
        }

        // =========================
        // POUNCE
        // =========================

        private void launchPounce() {

            if (!onGround()) return;

            double distance = Math.hypot(
                    lockedPosition.x - getX(),
                    lockedPosition.z - getZ()
            );

            double speed = Math.min(
                    1.45,
                    distance / 6.0
            );

            setDeltaMovement(
                    lockedDirection.x * speed,
                    0.38,
                    lockedDirection.z * speed
            );

            hasImpulse = true;

            playSound(
                    SoundEvents.PLAYER_ATTACK_KNOCKBACK,
                    1.0F,
                    1.2F
            );
        }

        private void pounceImpact() {

            particles(
                    ParticleTypes.CLOUD,
                    position(),
                    15,
                    0.6
            );

            for (LivingEntity target :
                    nearbyTargets(position(), 2.8)) {

                dealPhysicalDamage(
                        target,
                        POUNCE_DAMAGE,
                        1.1
                );
            }
        }

        // =========================
        // BLASTER
        // =========================

        private void blaster() {

            Vec3 origin = getEyePosition();

            Vec3 end = beamEnd(
                    origin,
                    lockedBeamDirection
            );

            playSound(
                    SoundEvents.GUARDIAN_ATTACK,
                    1.0F,
                    1.5F
            );

            particleLine(
                    origin,
                    end,
                    ParticleTypes.END_ROD,
                    0.15
            );

            particleLine(
                    origin,
                    end,
                    ParticleTypes.ELECTRIC_SPARK,
                    0.2
            );

            AABB searchBox = new AABB(
                    origin,
                    end
            ).inflate(0.75);

            List<LivingEntity> targets =
                    level().getEntitiesOfClass(
                            LivingEntity.class,
                            searchBox,
                            entity -> validTarget(entity)
                                    && (entity instanceof Player
                                    || entity == lockedTarget)
                    );

            for (LivingEntity target : targets) {

                AABB hitbox = target.getBoundingBox()
                        .inflate(0.3);

                if (hitbox.clip(origin, end).isPresent()
                        && hasLineOfSight(target)) {

                    target.addEffect(
                            new MobEffectInstance(
                                    ModMobEffects.STOP,
                                    PARALYSIS_DURATION,
                                    0
                            ),
                            CoeurlEntity.this
                    );

                    particles(
                            ParticleTypes.ELECTRIC_SPARK,
                            target.position().add(0, 1, 0),
                            25,
                            0.45
                    );
                }
            }
        }

        // =========================
        // THUNDER CHARGE
        // =========================

        private void thunderCharge() {

            playSound(
                    SoundEvents.LIGHTNING_BOLT_IMPACT,
                    1.2F,
                    1.1F
            );

            for (int i = 1; i <= 5; i++) {

                particleRing(
                        position(),
                        i,
                        ParticleTypes.ELECTRIC_SPARK
                );
            }

            for (LivingEntity target :
                    nearbyTargets(position(), CHARGE_RADIUS)) {

                dealThunderDamage(
                        target,
                        CHARGE_DAMAGE
                );

                target.knockback(
                        0.8,
                        getX() - target.getX(),
                        getZ() - target.getZ()
                );

                particles(
                        ParticleTypes.ELECTRIC_SPARK,
                        target.position().add(0, 1, 0),
                        15,
                        0.4
                );
            }
        }

        // =========================
        // THUNDER
        // =========================

        private void thunder() {

            Vec3 top = lockedPosition.add(0, 10, 0);

            particleLine(
                    top,
                    lockedPosition,
                    ParticleTypes.ELECTRIC_SPARK,
                    0.1
            );

            particleLine(
                    top,
                    lockedPosition,
                    ParticleTypes.END_ROD,
                    0.2
            );

            particles(
                    ParticleTypes.ELECTRIC_SPARK,
                    lockedPosition,
                    45,
                    0.9
            );

            playSound(
                    SoundEvents.LIGHTNING_BOLT_IMPACT,
                    1.3F,
                    0.9F
            );

            for (LivingEntity target :
                    nearbyTargets(lockedPosition, THUNDER_RADIUS)) {

                dealThunderDamage(
                        target,
                        THUNDER_DAMAGE
                );
            }
        }
    }
}