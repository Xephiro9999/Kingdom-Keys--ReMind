package online.remind.remind.entity.enemies;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

final class PackAttackGoal extends Goal {

    private static final int STOP_COOLDOWN_TICKS = 10;
    private static final int ATTACK_COOLDOWN_TICKS = 12;
    private static final int REPATH_INTERVAL_TICKS = 10;

    private final PackEnemyEntity mob;
    private LivingEntity committedTarget;
    private int elapsed = 0;
    private int cooldown = 0;
    private int repath = 0;

    PackAttackGoal(PackEnemyEntity mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean valid(LivingEntity target) {
        return target != null && target.isAlive() && target.level() == this.mob.level()
                && !this.mob.isAlliedTo(target)
                && (!(target instanceof Player player) || (!player.isCreative() && !player.isSpectator()));
    }

    @Override
    public boolean canUse() {
        return this.valid(this.mob.getTarget());
    }

    @Override
    public boolean canContinueToUse() {
        return this.valid(this.mob.getTarget());
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        this.committedTarget = null;
        this.elapsed = 0;
        this.cooldown = Math.max(this.cooldown, STOP_COOLDOWN_TICKS);
        this.mob.setPackAttacking(false);
        this.mob.getNavigation().stop();
    }

    private boolean inRange(LivingEntity target) {
        double range = this.mob.kind().range;
        return this.mob.distanceToSqr(target) <= range * range
                && this.mob.getSensing().hasLineOfSight(target);
    }

    @Override
    public void tick() {
        if (this.mob.level().isClientSide() || !this.mob.isAlive()) {
            return;
        }

        if (this.cooldown > 0) {
            this.cooldown--;
        }

        LivingEntity target = this.mob.getTarget();
        EnemyKind kind = this.mob.kind();

        if (this.committedTarget != null) {
            this.tickAttack(kind);
            return;
        }

        if (!this.valid(target)) {
            return;
        }

        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (this.inRange(target)) {
            this.mob.getNavigation().stop();

            if (this.cooldown <= 0) {
                this.committedTarget = target;
                this.elapsed = 0;
                this.mob.setPackAttacking(true);
                this.mob.playAction(kind.primaryAttack);
            }
        } else if (--this.repath <= 0) {
            this.repath = REPATH_INTERVAL_TICKS;
            this.mob.getNavigation().moveTo(target, 1.0D);
        }
    }

    private void tickAttack(EnemyKind kind) {
        this.mob.getNavigation().stop();

        if (this.valid(this.committedTarget)) {
            this.mob.getLookControl().setLookAt(this.committedTarget, 30.0F, 30.0F);
        }

        this.elapsed++;

        if (this.elapsed == kind.impactTick && this.valid(this.committedTarget) && this.inRange(this.committedTarget)) {
            this.mob.doHurtTarget(this.committedTarget);
        }

        if (this.elapsed >= kind.attackDuration) {
            this.committedTarget = null;
            this.mob.setPackAttacking(false);
            this.cooldown = ATTACK_COOLDOWN_TICKS;
        }
    }
}
