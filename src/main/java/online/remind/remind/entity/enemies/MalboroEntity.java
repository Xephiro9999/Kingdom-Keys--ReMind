package online.remind.remind.entity.enemies;

import java.util.*;
import online.remind.remind.entity.enemies.data.MonsterDefenseLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.remind.remind.effect.ModMobEffectsRM;

public class MalboroEntity extends PackEnemyEntity {

    private static final int REPATH_INTERVAL_TICKS = 10;
    private static final int MIN_RECOVERY_TICKS = 100;
    private static final int MAX_RECOVERY_TICKS = 200;
    private static final int BAD_BREATH_COOLDOWN_TICKS = 30 * 20;
    private static final int GREAT_BAD_BREATH_COOLDOWN_TICKS = 45 * 20;
    private static final int LAST_BREATH_FRAME = 34;
    private static final double GREAT_BREATH_HEALTH = 0.30D;
    private static final double BREATH = 13.0D;
    private static final double GREAT = 11.0D;
    private static final double CLOUD = 4.0D;
    private static final int CLOUD_TICKS = 120;
    private Vec3 gas;
    private int gasTicks;

    public MalboroEntity(EntityType<? extends MalboroEntity> type, Level level) {
        super(type, level, EnemyKind.MALBORO);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createPackAttributes(EnemyKind.MALBORO);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.getEffect().equals(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Float factor = MonsterDefenseLoader.override(kind().id, source);
        if (factor != null) {
            if (MonsterDefenseLoader.absorbOrBlock(this, amount, factor)) return false;
            return super.hurt(source, amount * factor);
        }

        if (source.is(KKDamageTypes.FIRE) || source.is(DamageTypeTags.IS_FIRE)) {
            amount *= 1.5F;
        } else if (source.is(KKDamageTypes.WATER)) {
            amount *= 0.5F;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MalboroCombatGoal());
        this.goalSelector.addGoal(5, this.wanderGoal());
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private enum Attack {
        // Impact, animation length and cooldown in ticks.
        BITE("bite", 13, 24, 48),
        VINE("vine_swipe", 13, 21, 80),
        BAD("breath", 24, 44, BAD_BREATH_COOLDOWN_TICKS),
        TOXIC("breath", 24, 44, 290),
        GREAT_BAD("breath", 24, 44, GREAT_BAD_BREATH_COOLDOWN_TICKS);

        private final String clip;
        private final int hit;
        private final int length;
        private final int cooldown;

        Attack(String clip, int hit, int length, int cooldown) {
            this.clip = clip;
            this.hit = hit;
            this.length = length;
            this.cooldown = cooldown;
        }
    }

    private boolean valid(LivingEntity e) {
        return e != null && e != this && e.level() == level() && e.isAlive() && !e.isSpectator()
                && !isAlliedTo(e) && !(e instanceof Player p && p.isCreative());
    }

    private boolean clear(Vec3 start, LivingEntity e) {
        return level().clip(new ClipContext(start, e.position().add(0, e.getBbHeight() * 0.55, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private Vec3 mouth() {
        return position().add(0, Math.min(2.1, getBbHeight() * 0.55), 0);
    }

    private List<LivingEntity> targets(Vec3 origin, double radius) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(radius),
                e -> (e instanceof Player || e == getTarget()) && valid(e)
                && e.position().distanceToSqr(origin) <= radius * radius
                && hasLineOfSight(e) && clear(mouth(), e));
    }

    static boolean inArc(Vec3 facing, Vec3 delta, double minCos) {
        double d = Math.hypot(delta.x, delta.z);
        return d < 0.001 || facing.x * delta.x + facing.z * delta.z >= minCos * d - 1.0e-9;
    }

    private void roll(LivingEntity e, Holder<MobEffect> effect, int percent, int seconds) {
        if (random.nextInt(100) < percent) {
            e.addEffect(new MobEffectInstance(effect, 20 * seconds, 0), this);
        }
    }

    private void afflict(LivingEntity e) {
        roll(e, MobEffects.POISON, 100, 15);
        roll(e, MobEffects.BLINDNESS, 75, 8);
        roll(e, ModMobEffectsRM.SILENCE, 65, 10);
        roll(e, ModMobEffectsRM.SLOW_RM, 75, 12);
        roll(e, ModMobEffectsRM.CONFUSE, 50, 8);
        roll(e, MobEffects.WEAKNESS, 60, 15);
        roll(e, ModMobEffectsRM.SLEEP, 30, 5);
    }

    private void puff(SimpleParticleType type, Vec3 pos, int count, double spread) {
        ((ServerLevel)level()).sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread, spread, 0.015);
    }

    private void outline(Vec3 base, double radius, Vec3 axis, double angle) {
        int n = (int)Math.ceil(2 * angle * radius);
        for (int i = 0; i <= n; i++) {
            Vec3 v = axis.yRot((float)(angle * (2.0 * i / n - 1)));
            puff(ParticleTypes.COMPOSTER, base.add(v.scale(radius)).add(0, 0.25, 0), 2, 0.08);
            if (angle < Math.PI && (i == 0 || i == n)) {
                for (int r = 1; r < radius; r++) {
                    puff(ParticleTypes.COMPOSTER, base.add(v.scale(r)).add(0, 0.25, 0), 1, 0);
                }
            }
        }
    }

    // The cloud stays at its original location even if the goal switches targets.
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || gas == null || !isAlive()) {
            return;
        }
        if (gasTicks % 4 == 0) {
            for (int i = 0; i < 12; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * CLOUD;
                puff(ParticleTypes.SNEEZE, gas.add(r * Math.cos(a), random.nextDouble() * 1.8, r * Math.sin(a)), 3, 0.22);
            }
        }
        if (gasTicks % 20 == 0) {
            Vec3 source = gas.add(0, 0.7, 0);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(gas, gas).inflate(CLOUD, 2, CLOUD),
                    t -> (t instanceof Player || t == getTarget()) && valid(t))) {
                Vec3 offset = e.position().subtract(gas);
                if (Math.abs(offset.y) <= 2 && Math.hypot(offset.x, offset.z) <= CLOUD && clear(source, e)) {
                    roll(e, MobEffects.POISON, 100, 4);
                }
            }
        }
        if (--gasTicks <= 0) {
            gas = null;
        }
    }

    private final class MalboroCombatGoal extends Goal {

        private final EnumMap<Attack, Integer> ready = new EnumMap<>(Attack.class);
        private final Set<UUID> exposed = new HashSet<>();
        private Attack attack;
        private LivingEntity locked;
        private Vec3 facing;
        private Vec3 mark;
        private int frame;
        private int nextAttackTick;
        private int nextPathTick;

        MalboroCombatGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return valid(getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return attack != null || canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            attack = null;
            locked = null;
            exposed.clear();
            setPackAttacking(false);
            getNavigation().stop();
            nextAttackTick = tickCount + MIN_RECOVERY_TICKS
                    + random.nextInt(MAX_RECOVERY_TICKS - MIN_RECOVERY_TICKS + 1);
        }

        private boolean available(Attack a) {
            return tickCount >= ready.getOrDefault(a, 0);
        }

        // Both breaths lock the same timer, including across the 30% HP threshold.
        private void startCooldown(Attack chosen) {
            int until = tickCount + chosen.cooldown;
            if (chosen == Attack.BAD || chosen == Attack.GREAT_BAD) {
                ready.put(Attack.BAD, until);
                ready.put(Attack.GREAT_BAD, until);
            } else {
                ready.put(chosen, until);
            }
        }

        private Attack chooseAttack(double distance) {
            if (distance <= GREAT && getHealth() <= getMaxHealth() * GREAT_BREATH_HEALTH && available(Attack.GREAT_BAD)) {
                return Attack.GREAT_BAD;
            }
            if (distance <= BREATH && available(Attack.BAD)
                    && (distance > kind().range || targets(position(), BREATH).size() > 1)) {
                return Attack.BAD;
            }
            if (distance <= kind().range * 0.75 && available(Attack.BITE)) {
                return Attack.BITE;
            }
            if (distance <= kind().range && available(Attack.VINE)) {
                return Attack.VINE;
            }
            if (distance <= BREATH && available(Attack.BAD)) {
                return Attack.BAD;
            }
            if (distance <= BREATH && available(Attack.TOXIC)) {
                return Attack.TOXIC;
            }
            return null;
        }

        @Override
        public void tick() {
            if (!isAlive() || level().isClientSide()) {
                return;
            }
            if (attack != null) {
                advance();
                return;
            }

            LivingEntity target = getTarget();
            if (!valid(target)) {
                return;
            }
            getLookControl().setLookAt(target, 45F, 30F);
            double distance = distanceTo(target);
            boolean visible = hasLineOfSight(target) && clear(mouth(), target);
            Attack chosen = visible && tickCount >= nextAttackTick ? chooseAttack(distance) : null;
            if (chosen == null) {
                if (visible && distance <= kind().range * 0.7) {
                    getNavigation().stop();
                } else if (tickCount >= nextPathTick) {
                    nextPathTick = tickCount + REPATH_INTERVAL_TICKS;
                    getNavigation().moveTo(target, 1.05);
                }
                return;
            }
            startAttack(chosen, target);
        }

        private void startAttack(Attack chosen, LivingEntity target) {
            getNavigation().stop();
            attack = chosen;
            locked = target;
            mark = target.position();
            Vec3 v = mark.subtract(position());
            facing = new Vec3(v.x, 0, v.z).normalize();
            if (facing.lengthSqr() < 0.01) {
                facing = new Vec3(0, 0, 1);
            }
            frame = 0;
            startCooldown(attack);
            setPackAttacking(true);
            playAction(attack.clip);
            if (attack.hit == 24) {
                playSound(SoundEvents.CREEPER_PRIMED, 1.4F, 0.6F);
                String warning = switch (attack) {
                    case BAD -> "Bad Breath! Dodge sideways!";
                    case GREAT_BAD -> "Great Bad Breath! Get over 11 blocks away!";
                    default -> "Toxic Cloud! Leave the marked circle!";
                };
                for (LivingEntity t : targets(position(), 18)) {
                    if (t instanceof Player p) {
                        p.displayClientMessage(Component.literal(warning), true);
                    }
                }
            }
        }

        private void advance() {
            frame++;
            getLookControl().setLookAt(getX() + facing.x * 10, getEyeY(), getZ() + facing.z * 10, 90F, 30F);

            if (frame < attack.hit && frame % 6 == 1) {
                showWarning();
            }

            if (frame == attack.hit) {
                impact();
            }

            if ((attack == Attack.BAD || attack == Attack.GREAT_BAD)
                    && frame >= attack.hit && frame <= LAST_BREATH_FRAME) {
                tickBreath();
            }

            if (frame >= attack.length) {
                stop();
            }
        }

        private void showWarning() {
            switch (attack) {
                case BAD -> outline(position(), BREATH, facing, Math.PI / 4);
                case GREAT_BAD -> outline(position(), GREAT, facing, Math.PI);
                case TOXIC -> outline(mark, CLOUD, facing, Math.PI);
                default -> puff(ParticleTypes.CRIT, mouth().add(facing.scale(getBbWidth() * 0.5)), 10, 0.35);
            }
        }

        private void impact() {
            float power = (float)getAttributeValue(Attributes.ATTACK_DAMAGE);
            switch (attack) {
                case BITE -> {
                    if (valid(locked) && distanceTo(locked) <= kind().range * 0.75 && hasLineOfSight(locked)
                            && clear(mouth(), locked) && inArc(facing, locked.position().subtract(position()), 0.65)
                            && locked.hurt(damageSources().mobAttack(MalboroEntity.this), power * 1.25F)) {
                        roll(locked, MobEffects.POISON, 45, 6);
                    }
                }
                case VINE -> {
                    for (LivingEntity e : targets(position(), kind().range)) {
                        if (inArc(facing, e.position().subtract(position()), 0)
                                && e.hurt(damageSources().mobAttack(MalboroEntity.this), power * 0.85F)) {
                            e.knockback(1.45, getX() - e.getX(), getZ() - e.getZ());
                        }
                    }
                }
                case TOXIC -> {
                    if (level().clip(new ClipContext(mouth(), mark.add(0, 0.7, 0), ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE, MalboroEntity.this)).getType() == HitResult.Type.MISS) {
                        gas = mark;
                        gasTicks = CLOUD_TICKS;
                    }
                }
                default -> playSound(SoundEvents.FIRE_EXTINGUISH, 1.4F, 0.55F);
            }
        }

        private void tickBreath() {
            boolean all = attack == Attack.GREAT_BAD;
            double radius = all ? GREAT : BREATH;
            for (LivingEntity e : targets(position(), radius)) {
                if ((all || inArc(facing, e.position().subtract(position()), Math.cos(Math.PI / 4)))
                        && exposed.add(e.getUUID())) {
                    afflict(e);
                }
            }
            if (frame % 2 == 0) {
                for (int i = 0; i < 16; i++) {
                    Vec3 dir = facing.yRot((float)((random.nextDouble() * 2 - 1) * (all ? Math.PI : Math.PI / 4)));
                    puff(ParticleTypes.SNEEZE, mouth().add(dir.scale(radius * random.nextDouble())), 5, 0.5);
                }
            }
        }
    }
}
