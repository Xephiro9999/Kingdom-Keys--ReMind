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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.remind.remind.effect.ModMobEffectsRM;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;

public class AhrimanEntity extends PackFlyingEnemyEntity {

    // =========================
    // COMBAT CONFIGURATION
    // =========================

    private static final int MIN_GLOBAL_CD = 5 * 20;
    private static final int MAX_GLOBAL_CD = 8 * 20;

    private static final double MIN_DISTANCE = 6.0;
    private static final double MAX_DISTANCE = 12.0;
    private static final double ATTACK_RANGE = 20.0;

    private static final double BEAM_RANGE = 20.0;
    private static final double GAZE_RANGE = 12.0;

    private static final float BEAM_DAMAGE = 1.25F;
    private static final float ORB_DAMAGE = 1.5F;

    private static final double ORB_SPEED = 0.45;
    private static final int ORB_LIFETIME = 60;

    private static final int BLIND_DURATION = 5 * 20;
    private static final int CONFUSE_DURATION = 6 * 20;
    private static final int SILENCE_DURATION = 6 * 20;

    // =========================
    // DARK ORB DATA
    // =========================

    private Vec3 orbPosition;
    private Vec3 orbDirection;
    private int orbAge;
    private LivingEntity orbTarget;

    public AhrimanEntity(
            EntityType<? extends AhrimanEntity> type,
            Level level
    ) {
        super(type, level, EnemyKind.AHRIMAN);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createPackAttributes(EnemyKind.AHRIMAN);
    }

    // =========================
    // ELEMENTAL RESISTANCES
    // =========================

    @Override
    public boolean hurt(DamageSource source, float amount) {

        if (source.is(KKDamageTypes.DARKNESS)) {
            amount *= 0.5F;
        }

        if (source.is(KKDamageTypes.LIGHT)) {
            amount *= 1.5F;
        }

        return super.hurt(source, amount);
    }

    // =========================
    // AI GOALS
    // =========================

    @Override
    protected void registerGoals() {

        goalSelector.addGoal(
                1,
                new AhrimanCombatGoal()
        );

        goalSelector.addGoal(
                5,
                wanderGoal()
        );

        goalSelector.addGoal(
                6,
                new LookAtPlayerGoal(this, Player.class, 12F)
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

        EYE_BEAM("eye_beam", 16, 25, 6 * 20),

        DARK_ORB("spellcast", 22, 32, 8 * 20),

        GAZE("eye_beam", 16, 25, 15 * 20),

        SILENCE("spellcast", 22, 32, 20 * 20);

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

    private void darknessDamage(
            LivingEntity target,
            float multiplier
    ) {

        if (!validTarget(target)) return;

        float damage = (float) getAttributeValue(
                Attributes.ATTACK_DAMAGE
        );

        target.hurt(
                KKDamageTypes.getElementalDamage(
                        KKDamageTypes.DARKNESS,
                        this,
                        this
                ),
                damage * multiplier
        );
    }

    // =========================
    // PARTICLES
    // =========================

    private void particles(
            SimpleParticleType particle,
            Vec3 pos,
            int count,
            double spread
    ) {

        if (!(level() instanceof ServerLevel server)) return;

        server.sendParticles(
                particle,
                pos.x,
                pos.y,
                pos.z,
                count,
                spread,
                spread,
                spread,
                0.015
        );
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
                    0.02
            );
        }
    }

    private Vec3 clipToWall(Vec3 start, Vec3 end) {

        BlockHitResult result = level().clip(
                new ClipContext(
                        start,
                        end,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        this
                )
        );

        return result.getType() == HitResult.Type.MISS
                ? end
                : result.getLocation();
    }

    // =========================
    // DARK ORB PROJECTILE
    // =========================

    @Override
    public void tick() {

        super.tick();

        if (level().isClientSide()) return;

        if (!isAlive()) {
            clearOrb();
            return;
        }

        if (orbPosition != null) {
            tickDarkOrb();
        }
    }

    private void clearOrb() {
        orbPosition = null;
        orbDirection = null;
        orbTarget = null;
        orbAge = 0;
    }

    private void tickDarkOrb() {

        orbAge++;

        if (orbAge > ORB_LIFETIME) {
            clearOrb();
            return;
        }

        Vec3 previous = orbPosition;

        Vec3 intended = previous.add(
                orbDirection.scale(ORB_SPEED)
        );

        Vec3 next = clipToWall(previous, intended);

        boolean hitWall =
                next.distanceToSqr(intended) > 0.000001;

        particles(
                ParticleTypes.PORTAL,
                previous,
                8,
                0.18
        );

        particles(
                ParticleTypes.SQUID_INK,
                previous,
                3,
                0.12
        );

        particles(
                ParticleTypes.WITCH,
                previous,
                3,
                0.15
        );

        AABB search = new AABB(
                previous,
                next
        ).inflate(0.5);

        List<LivingEntity> targets =
                level().getEntitiesOfClass(
                        LivingEntity.class,
                        search,
                        entity -> validTarget(entity)
                                && (entity instanceof Player
                                || entity == orbTarget)
                );

        LivingEntity closest = null;
        double closestDistance = Double.MAX_VALUE;

        for (LivingEntity target : targets) {

            AABB box = target.getBoundingBox()
                    .inflate(0.3);

            var intersection = box.clip(previous, next);

            if (!box.contains(previous)
                    && intersection.isEmpty()) {
                continue;
            }

            Vec3 hit = box.contains(previous)
                    ? previous
                    : intersection.get();

            double distance = previous.distanceToSqr(hit);

            if (distance < closestDistance) {
                closestDistance = distance;
                closest = target;
            }
        }

        if (closest != null) {

            darknessDamage(closest, ORB_DAMAGE);

            explodeOrb(next);

            clearOrb();
            return;
        }

        if (hitWall) {

            explodeOrb(next);

            clearOrb();
            return;
        }

        orbPosition = next;
    }

    private void explodeOrb(Vec3 position) {

        particles(
                ParticleTypes.PORTAL,
                position,
                35,
                0.6
        );

        particles(
                ParticleTypes.SQUID_INK,
                position,
                15,
                0.35
        );

        level().playSound(
                null,
                position.x,
                position.y,
                position.z,
                SoundEvents.ENDERMAN_TELEPORT,
                getSoundSource(),
                0.8F,
                0.65F
        );
    }

    // =========================
    // COMBAT AI
    // =========================

    private final class AhrimanCombatGoal extends Goal {

        private final EnumMap<Attack, Integer> cooldowns =
                new EnumMap<>(Attack.class);

        private Attack currentAttack;
        private Attack lastAttack;

        private LivingEntity lockedTarget;
        private Vec3 lockedDirection;

        private int attackTick;
        private int nextAttackTick;
        private int nextMovementTick;

        private int strafeDirection = 1;

        AhrimanCombatGoal() {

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
            return tickCount >= cooldowns.getOrDefault(
                    attack,
                    0
            );
        }

        // =========================
        // FLYING MOVEMENT
        // =========================

        private void maintainDistance(LivingEntity target) {

            if (tickCount < nextMovementTick) return;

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

            if (random.nextFloat() < 0.20F) {
                strafeDirection *= -1;
            }

            Vec3 sideways = new Vec3(
                    -away.z,
                    0,
                    away.x
            ).scale(strafeDirection);

            double height = target.getY()
                    + 2.5
                    + random.nextDouble() * 1.5;

            Vec3 destination;

            if (distance < MIN_DISTANCE) {

                // Retreat from approaching players.
                destination = target.position()
                        .add(away.scale(9))
                        .add(sideways.scale(2));

            } else if (distance > MAX_DISTANCE
                    || !hasLineOfSight(target)) {

                // Approach from the air.
                destination = target.position()
                        .add(away.scale(8));

            } else {

                // Circle the target.
                destination = position()
                        .add(sideways.scale(4));
            }

            getNavigation().moveTo(
                    destination.x,
                    height,
                    destination.z,
                    1.15
            );
        }

        // =========================
        // ATTACK SELECTION
        // =========================

        private Attack chooseAttack(double distance) {

            if (distance <= GAZE_RANGE
                    && ready(Attack.GAZE)
                    && random.nextFloat() < 0.30F) {

                return Attack.GAZE;
            }

            if (ready(Attack.SILENCE)
                    && random.nextFloat() < 0.25F) {

                return Attack.SILENCE;
            }

            if (ready(Attack.DARK_ORB)
                    && lastAttack != Attack.DARK_ORB
                    && random.nextBoolean()) {

                return Attack.DARK_ORB;
            }

            if (ready(Attack.EYE_BEAM)
                    && lastAttack != Attack.EYE_BEAM) {

                return Attack.EYE_BEAM;
            }

            if (ready(Attack.DARK_ORB)) {
                return Attack.DARK_ORB;
            }

            if (ready(Attack.EYE_BEAM)) {
                return Attack.EYE_BEAM;
            }

            if (distance <= GAZE_RANGE
                    && ready(Attack.GAZE)) {

                return Attack.GAZE;
            }

            if (ready(Attack.SILENCE)) {
                return Attack.SILENCE;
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

            getLookControl().setLookAt(
                    target,
                    45F,
                    45F
            );

            double distance = distanceTo(target);

            if (distance <= ATTACK_RANGE
                    && hasLineOfSight(target)
                    && tickCount >= nextAttackTick) {

                Attack chosen = chooseAttack(distance);

                if (chosen != null) {

                    startAttack(chosen, target);
                    return;
                }
            }

            maintainDistance(target);
        }

        private void startAttack(
                Attack attack,
                LivingEntity target
        ) {

            currentAttack = attack;

            lockedTarget = target;

            lockedDirection = target.position()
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

                case EYE_BEAM, GAZE ->
                        playSound(
                                SoundEvents.GUARDIAN_ATTACK,
                                0.8F,
                                1.5F
                        );

                case DARK_ORB, SILENCE ->
                        playSound(
                                SoundEvents.EVOKER_PREPARE_ATTACK,
                                0.8F,
                                1.3F
                        );
            }
        }

        private void tickAttack() {

            attackTick++;

            getNavigation().stop();

            setDeltaMovement(
                    getDeltaMovement().scale(0.65)
            );

            getLookControl().setLookAt(
                    getX() + lockedDirection.x * 10,
                    getEyeY() + lockedDirection.y * 10,
                    getZ() + lockedDirection.z * 10,
                    90F,
                    90F
            );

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

        // =========================
        // TELEGRAPHS
        // =========================

        private void telegraph() {

            Vec3 eye = getEyePosition();

            switch (currentAttack) {

                case EYE_BEAM -> {

                    particles(
                            ParticleTypes.PORTAL,
                            eye,
                            5,
                            0.15
                    );

                    if (attackTick % 4 == 0) {

                        Vec3 end = clipToWall(
                                eye,
                                eye.add(
                                        lockedDirection.scale(
                                                BEAM_RANGE
                                        )
                                )
                        );

                        particleLine(
                                eye,
                                end,
                                ParticleTypes.WITCH,
                                0.85
                        );
                    }
                }

                case DARK_ORB -> {

                    particles(
                            ParticleTypes.SQUID_INK,
                            eye.add(lockedDirection),
                            3,
                            0.15
                    );

                    particles(
                            ParticleTypes.PORTAL,
                            eye.add(lockedDirection),
                            8,
                            0.25
                    );
                }

                case GAZE -> {

                    particles(
                            ParticleTypes.ANGRY_VILLAGER,
                            eye,
                            1,
                            0.2
                    );

                    particles(
                            ParticleTypes.CRIMSON_SPORE,
                            eye,
                            6,
                            0.45
                    );
                }

                case SILENCE -> {

                    particles(
                            ParticleTypes.ENCHANT,
                            eye,
                            8,
                            0.5
                    );

                    if (validTarget(lockedTarget)) {

                        particles(
                                ParticleTypes.ENCHANT,
                                lockedTarget.getEyePosition(),
                                4,
                                0.35
                        );
                    }
                }
            }
        }

        private void performAttack() {

            switch (currentAttack) {

                case EYE_BEAM -> eyeBeam();

                case DARK_ORB -> darkOrb();

                case GAZE -> gaze();

                case SILENCE -> silence();
            }
        }

        // =========================
        // EYE BEAM
        // =========================

        private void eyeBeam() {

            Vec3 origin = getEyePosition();

            Vec3 end = clipToWall(
                    origin,
                    origin.add(
                            lockedDirection.scale(BEAM_RANGE)
                    )
            );

            particleLine(
                    origin,
                    end,
                    ParticleTypes.WITCH,
                    0.15
            );

            particleLine(
                    origin,
                    end,
                    ParticleTypes.SQUID_INK,
                    0.2
            );

            playSound(
                    SoundEvents.GUARDIAN_ATTACK,
                    1.2F,
                    0.7F
            );

            AABB search = new AABB(
                    origin,
                    end
            ).inflate(0.75);

            List<LivingEntity> targets =
                    level().getEntitiesOfClass(
                            LivingEntity.class,
                            search,
                            entity -> validTarget(entity)
                                    && (entity instanceof Player
                                    || entity == lockedTarget)
                    );

            for (LivingEntity target : targets) {

                AABB hitbox = target.getBoundingBox()
                        .inflate(0.25);

                if (hitbox.clip(origin, end).isPresent()
                        && hasLineOfSight(target)) {

                    darknessDamage(target, BEAM_DAMAGE);
                }
            }
        }

        // =========================
        // DARK ORB
        // =========================

        private void darkOrb() {

            orbPosition = getEyePosition();
            orbDirection = lockedDirection;
            orbTarget = lockedTarget;
            orbAge = 0;

            playSound(
                    SoundEvents.BLAZE_SHOOT,
                    1.0F,
                    0.65F
            );
        }

        // =========================
        // GAZE
        // =========================

        private void gaze() {

            playSound(
                    SoundEvents.ENDERMAN_SCREAM,
                    0.65F,
                    1.4F
            );

            List<Player> players =
                    level().getEntitiesOfClass(
                            Player.class,
                            getBoundingBox().inflate(GAZE_RANGE),
                            player -> validTarget(player)
                                    && distanceTo(player) <= GAZE_RANGE
                                    && hasLineOfSight(player)
                    );

            for (Player player : players) {

                Vec3 towardAhriman = getEyePosition()
                        .subtract(player.getEyePosition())
                        .normalize();

                Vec3 playerLook = player.getLookAngle()
                        .normalize();

                // Looking away avoids Gaze.
                if (playerLook.dot(towardAhriman) < 0.5) {
                    continue;
                }

                player.addEffect(
                        new MobEffectInstance(
                                MobEffects.BLINDNESS,
                                BLIND_DURATION,
                                0
                        ),
                        AhrimanEntity.this
                );

                player.addEffect(
                        new MobEffectInstance(
                                ModMobEffectsRM.CONFUSE,
                                CONFUSE_DURATION,
                                0
                        ),
                        AhrimanEntity.this
                );

                particles(
                        ParticleTypes.WITCH,
                        player.getEyePosition(),
                        25,
                        0.4
                );
            }
        }

        // =========================
        // SILENCE
        // =========================

        private void silence() {

            if (!validTarget(lockedTarget)) return;

            if (!hasLineOfSight(lockedTarget)) return;

            if (distanceTo(lockedTarget) > ATTACK_RANGE) {
                return;
            }

            lockedTarget.addEffect(
                    new MobEffectInstance(
                            ModMobEffectsRM.SILENCE,
                            SILENCE_DURATION,
                            0
                    ),
                    AhrimanEntity.this
            );

            particles(
                    ParticleTypes.ENCHANT,
                    lockedTarget.getEyePosition(),
                    35,
                    0.5
            );

            playSound(
                    SoundEvents.EVOKER_CAST_SPELL,
                    1.0F,
                    1.25F
            );
        }
    }
}