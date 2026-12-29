package online.remind.remind.entity.enemies;

import online.remind.remind.entity.enemies.data.MonsterDefenseLoader;
import online.remind.remind.reactioncommands.TriggerRC;
import net.minecraft.world.damagesource.DamageSource;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;

public class BehemothEntity extends PackEnemyEntity {

    private static final int REPATH_INTERVAL_TICKS = 10;
    private static final int NORMAL_RECOVERY_TICKS = 15;
    private static final int ENRAGED_RECOVERY_TICKS = 8;
    private static final int ECLIPTIC_WINDUP_TICKS = 67;
    private static final int COMET_LIFETIME_TICKS = 125;
    private static final int COMET_COUNT = 4;
    private static final int MIN_COMET_BLOCKS = 10;
    private static final double FIRST_PHASE_HEALTH = 0.65D;
    private static final double SECOND_PHASE_HEALTH = 0.30D;
    private static final double ECLIPTIC_RADIUS = 24.0D;
    private static final double FINAL_RADIUS = 12.0D;
    private static final double MARK_RADIUS = 3.5D;

    private boolean fought;

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Leave positive multipliers to FFDamageHandler at the original damage stage.
        if (!TriggerRC.isTriggerDamage(source, this) && MonsterDefenseLoader.absorbOrBlock(
                this, amount, MonsterDefenseLoader.override(kind().id, source))) {
            return false;
        }
        return super.hurt(source, amount);
    }

    public BehemothEntity(EntityType<? extends BehemothEntity> type, Level level) {
        super(type, level, EnemyKind.BEHEMOTH);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createPackAttributes(EnemyKind.BEHEMOTH);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BehemothCombatGoal());
        this.goalSelector.addGoal(5, this.wanderGoal());
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private enum Move {
        CLAW("claw_swipe", 15, 25, 42),
        CHARGE("charge", 21, 32, 155),
        SLAM("ground_slam", 25, 38, 128),
        ROAR("roar", 17, 31, 210),
        METEOR("spellcast", 33, 48, 185),
        ECLIPTIC("spellcast", 33, 48, 240);

        private final String clip;
        private final int hit;
        private final int length;
        private final int cooldown;

        Move(String clip, int hit, int length, int cooldown) {
            this.clip = clip;
            this.hit = hit;
            this.length = length;
            this.cooldown = cooldown;
        }
    }

    private boolean eligible(LivingEntity e) {
        return e != null && e != this && e.level() == level() && e.isAlive()
                && !isAlliedTo(e) && !e.isSpectator() && !(e instanceof Player p && p.isCreative());
    }

    private List<LivingEntity> nearby(double radius) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius),
                e -> (e instanceof Player || e == getTarget()) && eligible(e)
                && distanceToSqr(e) <= radius * radius && hasLineOfSight(e));
    }

    private void message(String text) {
        for (LivingEntity e : nearby(30)) {
            if (e instanceof Player p) {
                p.displayClientMessage(Component.literal(text), true);
            }
        }
    }

    private void particles(SimpleParticleType type, Vec3 pos, int count, double spread) {
        ((ServerLevel)level()).sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread, spread, 0.01);
    }

    private void ring(Vec3 center, double radius, SimpleParticleType type) {
        int points = Math.max(16, (int)(radius * 4));
        for (int i = 0; i < points; i++) {
            double a = i * 2 * Math.PI / points;
            particles(type, center.add(radius * Math.cos(a), 0.18, radius * Math.sin(a)), 1, 0);
        }
    }

    private void strike(LivingEntity e, double multiplier, boolean magic, double push) {
        float damage = (float)(getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier);
        if (e.hurt(magic ? KKDamageTypes.getElementalDamage(KKDamageTypes.DARKNESS, this, this)
                : damageSources().mobAttack(this), damage) && push > 0) {
            e.knockback(push, getX() - e.getX(), getZ() - e.getZ());
        }
    }

    private void blast(Vec3 pos) {
        particles(ParticleTypes.EXPLOSION_EMITTER, pos.add(0, 1, 0), 1, 0);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.7F, 0.75F);
    }

    private static Vec3 horizontal(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    // Vanilla display packets, no terrain writes. Each piece belongs to one cast.
    private static final class CometBlock extends Display.BlockDisplay {
        private final BehemothEntity boss;
        private final long expires;
        CometBlock(ServerLevel world, BehemothEntity boss, BlockPos cell, Block material) {
            super(EntityType.BLOCK_DISPLAY, world);
            this.boss = boss;
            expires = world.getGameTime() + COMET_LIFETIME_TICKS;
            setPos(cell.getX(), cell.getY(), cell.getZ());
            CompoundTag data = saveWithoutId(new CompoundTag());
            data.put("block_state", NbtUtils.writeBlockState(material.defaultBlockState()));
            readAdditionalSaveData(data);
            setInvulnerable(true);
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        public void tick() {
            super.tick();
            if (!boss.isAlive() || boss.level() != level() || level().getGameTime() >= expires) {
                discard();
            }
        }
    }

    private final List<CometBlock> cover = new ArrayList<>();

    private void clearCover() {
        for (CometBlock b : cover) {
            if (!b.isRemoved()) {
                b.discard();
            }
        }
        cover.clear();
    }

    private void buildComet(Vec3 site) {
        ServerLevel world = (ServerLevel)level();
        BlockPos base = BlockPos.containing(site);
        boolean grounded = false;
        for (int y = 2; y >= -3; y--) {
            BlockPos p = base.above(y);
            if (world.hasChunkAt(p) && world.getBlockState(p).isAir()
                    && !world.getBlockState(p.below()).getCollisionShape(world, p.below()).isEmpty()) {
                grounded = true;
                base = p;
                break;
            }
        }
        if (!grounded) {
            return;
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = 0; y <= 2; y++) {
                    int r = x * x + z * z;
                    if ((y == 2 && r > 1) || (y == 0 && r == 2)) {
                        continue;
                    }
                    BlockPos cell = base.offset(x, y, z);
                    if (!world.hasChunkAt(cell) || !world.getBlockState(cell).isAir()) {
                        continue;
                    }
                    Block material = y == 2 && r == 0 ? Blocks.SEA_LANTERN
                            : y == 1 && r == 1 ? Blocks.CRYING_OBSIDIAN
                            : y == 0 ? Blocks.POLISHED_BLACKSTONE : Blocks.BLUE_ICE;
                    CometBlock piece = new CometBlock(world, this, cell, material);
                    if (world.addFreshEntity(piece)) {
                        cover.add(piece);
                    }
                }
            }
        }
    }

    // Ray from the fixed blast origin to the player's torso, clipped to each visible cube.
    static boolean blocksRay(Vec3 from, Vec3 to, Vec3 corner) {
        double enter = 0, exit = 1;
        for (int i = 0; i < 3; i++) {
            double a = i == 0 ? from.x : i == 1 ? from.y : from.z;
            double b = i == 0 ? to.x : i == 1 ? to.y : to.z;
            double low = i == 0 ? corner.x : i == 1 ? corner.y : corner.z;
            double delta = b - a;
            if (Math.abs(delta) < 1e-8) {
                if (a < low || a > low + 1) {
                    return false;
                }
                continue;
            }
            double t0 = (low - a) / delta, t1 = (low + 1 - a) / delta;
            enter = Math.max(enter, Math.min(t0, t1));
            exit = Math.min(exit, Math.max(t0, t1));
            if (exit <= enter) {
                return false;
            }
        }
        return enter > 0 && exit < 1;
    }

    private boolean sheltered(Vec3 origin, LivingEntity e) {
        Vec3 from = origin.add(0, 1.5, 0);
        Vec3 to = e.position().add(0, e.getBbHeight() * 0.55, 0);
        boolean blocked = false;
        for (CometBlock piece : cover) {
            if (piece.isRemoved()) {
                continue;
            }
            if (new net.minecraft.world.phys.AABB(piece.blockPosition()).contains(to)) {
                return false;
            }
            if (blocksRay(from, to, piece.position())) {
                blocked = true;
            }
        }
        return blocked;
    }

    private final class BehemothCombatGoal extends Goal {

        private final EnumMap<Move, Integer> ready = new EnumMap<>(Move.class);
        private final List<Vec3> marks = new ArrayList<>();
        private final Set<UUID> struck = new HashSet<>();
        private Move move;
        private int time;
        private int nextAttackTick;
        private int phase;
        private int nextPathTick;
        private Vec3 facing;
        private Vec3 center;
        private boolean rushing;

        BehemothCombatGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return eligible(getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return move != null || canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            if (rushing) {
                setDeltaMovement(0, getDeltaMovement().y, 0);
            }
            rushing = false;
            move = null;
            clearCover();
            marks.clear();
            struck.clear();
            setPackAttacking(false);
            getNavigation().stop();
            nextAttackTick = tickCount + (getHealth() <= getMaxHealth() * SECOND_PHASE_HEALTH
                    ? ENRAGED_RECOVERY_TICKS : NORMAL_RECOVERY_TICKS);
        }

        private boolean available(Move m) {
            return tickCount >= ready.getOrDefault(m, 0);
        }

        private Move chooseAttack(double distance) {
            if (phase < 2 && getHealth() <= getMaxHealth() * (phase == 0 ? FIRST_PHASE_HEALTH : SECOND_PHASE_HEALTH)
                    && available(Move.ECLIPTIC)) {
                return Move.ECLIPTIC;
            }
            if (distance > kind().range && distance <= 18 && available(Move.CHARGE)) {
                return Move.CHARGE;
            }
            if (distance <= 10 && available(Move.SLAM) && (!available(Move.CLAW) || random.nextBoolean())) {
                return Move.SLAM;
            }
            if (distance <= 12 && available(Move.ROAR) && !available(Move.CLAW)) {
                return Move.ROAR;
            }
            if (distance <= kind().range && available(Move.CLAW)) {
                return Move.CLAW;
            }
            if (distance <= 24 && available(Move.METEOR)) {
                return Move.METEOR;
            }
            if (distance <= 12 && available(Move.ROAR)) {
                return Move.ROAR;
            }
            return null;
        }

        @Override
        public void tick() {
            if (level().isClientSide() || !isAlive()) {
                return;
            }
            if (move != null) {
                advance();
                return;
            }
            LivingEntity target = getTarget();
            if (!eligible(target)) {
                return;
            }
            getLookControl().setLookAt(target, 45F, 30F);
            double distance = distanceTo(target);
            boolean visible = hasLineOfSight(target);
            Move selected = visible && tickCount >= nextAttackTick ? chooseAttack(distance) : null;
            if (selected == null) {
                if (visible && distance <= kind().range) {
                    getNavigation().stop();
                } else if (tickCount >= nextPathTick) {
                    nextPathTick = tickCount + REPATH_INTERVAL_TICKS;
                    getNavigation().moveTo(target, 1.1);
                }
                return;
            }
            startAttack(selected, target);
        }

        private void startAttack(Move selected, LivingEntity target) {
            move = selected;
            fought = true;
            getNavigation().stop();
            time = 0;
            center = position();
            facing = horizontal(target.position().subtract(center)).normalize();
            if (facing.lengthSqr() < 0.01) {
                facing = new Vec3(0, 0, 1);
            }
            ready.put(move, tickCount + move.cooldown);
            setPackAttacking(true);
            if (move == Move.ECLIPTIC) {
                if (!buildCometRing()) {
                    clearCover();
                    message("Ecliptic Meteor fizzled. No room for cover.");
                    stop();
                    return;
                }
                message("Ecliptic Meteor! Hide behind an ice comet or leave the ring!");
            } else {
                playAction(move.clip);
                if (move == Move.METEOR) {
                    marks.add(target.position());
                    for (LivingEntity e : nearby(24)) {
                        if (e != target && marks.size() < 4) {
                            marks.add(e.position());
                        }
                    }
                    message("Meteor! Move out of the flame circles!");
                }
            }
            playSound(SoundEvents.RAVAGER_ROAR, 1F, move == Move.ECLIPTIC ? 0.5F : 1F);
        }

        private boolean buildCometRing() {
            // Finish all four sites even if one fails, then clean up the cast together.
            boolean complete = true;

            for (int i = 0; i < COMET_COUNT; i++) {
                int before = cover.size();
                double angle = i * Math.PI / 2 + phase * Math.PI / 4;
                buildComet(center.add(7 * Math.cos(angle), 0, 7 * Math.sin(angle)));

                if (cover.size() - before < MIN_COMET_BLOCKS) {
                    complete = false;
                }
            }

            return complete;
        }

        private void advance() {
            time++;
            getLookControl().setLookAt(getX() + facing.x * 10, getEyeY(), getZ() + facing.z * 10, 90F, 30F);
            int lead = move == Move.ECLIPTIC ? ECLIPTIC_WINDUP_TICKS : 0;
            int frame = time - lead;
            if (frame == 0) {
                playAction(move.clip);
            }
            if (frame < move.hit && time % 4 == 1) {
                warn();
            }
            if (move == null) {
                return;
            }
            if (move == Move.CHARGE) {
                tickCharge(frame);
            }

            if (frame == move.hit) {
                impact();
            }
            if (frame >= move.length) {
                stop();
            }
        }

        private void tickCharge(int frame) {
            if (frame >= move.hit - 7 && frame <= move.hit + 6) {
                if (frame == move.hit - 7) {
                    rushing = true;
                }
                if (horizontalCollision && frame > move.hit - 7) {
                    rushing = false;
                }
                Vec3 speed = facing.scale(rushing ? 1.05 : 0);
                setDeltaMovement(speed.x, getDeltaMovement().y, speed.z);
                for (LivingEntity e : nearby(getBbWidth() * 0.5 + 1.6)) {
                    if (struck.add(e.getUUID())) {
                        strike(e, 1.35, false, 1.6);
                    }
                }
            }
            if (frame == move.hit + 7) {
                setDeltaMovement(0, getDeltaMovement().y, 0);
                rushing = false;
            }
        }

        private void warn() {
            switch (move) {
                case ECLIPTIC -> {
                    if (time % 12 == 1) {
                        ring(center, ECLIPTIC_RADIUS, ParticleTypes.FLAME);
                    }
                    if (cover.stream().anyMatch(Entity::isRemoved)) {
                        message("Comet cover lost. Ecliptic Meteor cancelled.");
                        stop();
                        return;
                    }
                    for (LivingEntity e : nearby(ECLIPTIC_RADIUS)) {
                        if (e instanceof Player p) {
                            p.displayClientMessage(Component.literal(
                                    "Ecliptic " + ((119 - time) / 20) + "s | " +
                                    (sheltered(center, e) ? "COVERED" : "Hide behind an ice comet!")), true);
                        }
                    }
                }
                case METEOR -> {
                    for (Vec3 m : marks) {
                        ring(m, MARK_RADIUS, ParticleTypes.FLAME);
                        particles(ParticleTypes.FLAME, m.add(0, (33 - time) * 0.5, 0), 16, 0.4);
                    }
                }
                case CHARGE -> {
                    if (time < 14) {
                        for (int i = 1; i <= 16; i++) {
                            particles(ParticleTypes.FLAME, center.add(facing.scale(i)).add(0, 0.3, 0), 2, 0.1);
                        }
                    }
                }
                case SLAM -> ring(position(), 10, ParticleTypes.FLAME);
                case ROAR -> ring(position(), 12, ParticleTypes.CLOUD);
                case CLAW -> particles(ParticleTypes.CRIT, position().add(facing.scale(kind().range * 0.7)).add(0, 1, 0), 12, 0.6);
            }
        }

        private void impact() {
            switch (move) {
                case CLAW -> {
                    for (LivingEntity e : nearby(kind().range)) {
                        if (horizontal(e.position().subtract(position())).normalize().dot(facing) >= 0.42) {
                            strike(e, 1, false, 0.8);
                        }
                    }
                }
                case CHARGE -> playSound(SoundEvents.RAVAGER_ATTACK, 1F, 0.8F);
                case SLAM -> {
                    blast(position());
                    for (LivingEntity e : nearby(10)) {
                        if (Math.abs(e.getY() - getY()) < 2.5) {
                            strike(e, 1.4, false, 1.25);
                        }
                    }
                }
                case ROAR -> {
                    playSound(SoundEvents.RAVAGER_ROAR, 2F, 0.7F);
                    for (LivingEntity e : nearby(12)) {
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                        e.knockback(1.5, getX() - e.getX(), getZ() - e.getZ());
                    }
                }
                case METEOR -> {
                    for (Vec3 m : marks) {
                        blast(m);
                    }
                    for (LivingEntity e : nearby(28)) {
                        if (marks.stream().anyMatch(m -> m.distanceToSqr(e.position()) <= MARK_RADIUS * MARK_RADIUS)) {
                            strike(e, 1.65, true, 0);
                        }
                    }
                }
                case ECLIPTIC -> {
                    if (cover.isEmpty() || cover.stream().anyMatch(Entity::isRemoved)) {
                        clearCover();
                        return;
                    }
                    phase++;
                    blast(center);
                    for (LivingEntity e : nearby(32)) {
                        if (center.distanceToSqr(e.position()) <= ECLIPTIC_RADIUS * ECLIPTIC_RADIUS
                                && !sheltered(center, e)) {
                            strike(e, 3.5, true, 0);
                        }
                    }
                    for (CometBlock b : cover) {
                        particles(ParticleTypes.SNOWFLAKE, b.position().add(0.5, 0.5, 0.5), 4, 0.35);
                    }
                    clearCover();
                }
            }
        }
    }

    @Override
    protected void tickDeath() {
        if (!cover.isEmpty()) {
            clearCover();
        }
        if (fought && !level().isClientSide()) {
            if (deathTime == 0) {
                message("Final Meteor! Get 12 blocks away!");
            }
            if (deathTime < 36 && deathTime % 4 == 0) {
                ring(position(), FINAL_RADIUS, ParticleTypes.FLAME);
                particles(ParticleTypes.FLAME, position().add(0, (36 - deathTime) * 0.5, 0), 32, 0.7);
            }
            if (deathTime == 35) {
                blast(position());
                for (LivingEntity e : nearby(FINAL_RADIUS)) {
                    strike(e, 2.25, true, 0);
                }
            }
        }
        super.tickDeath();
    }
}
