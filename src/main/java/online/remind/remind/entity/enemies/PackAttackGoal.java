package online.remind.remind.entity.enemies;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** A small server-side attack state machine. Run damage once, on the authored impact tick. */
final class PackAttackGoal extends Goal {
    private final PackEnemyEntity mob;
    private LivingEntity committedTarget;
    private int elapsed, cooldown, repath;

    PackAttackGoal(PackEnemyEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean valid(LivingEntity target) {
        return target != null && target.isAlive() && target.level() == mob.level()
                && !mob.isAlliedTo(target)
                && (!(target instanceof Player player) || (!player.isCreative() && !player.isSpectator()));
    }

    @Override
    public boolean canUse() {
        return valid(mob.getTarget());
    }

    @Override
    public boolean canContinueToUse() {
        return valid(mob.getTarget());
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        committedTarget = null;
        elapsed = 0;
        cooldown = Math.max(cooldown, 10);
        mob.setPackAttacking(false);
        mob.getNavigation().stop();
    }

    private boolean inRange(LivingEntity target) {
        double range = mob.kind().range;
        // Check line of sight at both windup and impact.
        return mob.distanceToSqr(target) <= range * range && mob.getSensing().hasLineOfSight(target);
    }

    @Override
    public void tick() {
        if (mob.level().isClientSide() || !mob.isAlive()) return;
        if (cooldown > 0) cooldown--;
        LivingEntity target = mob.getTarget();
        EnemyKind kind = mob.kind();

        if (committedTarget != null) {
            mob.getNavigation().stop();
            if (valid(committedTarget)) {
                mob.getLookControl().setLookAt(committedTarget, 30.0F, 30.0F);
            }
            elapsed++;
            if (elapsed == kind.impactTick && valid(committedTarget) && inRange(committedTarget)) {
                // Vanilla mob attack is intentionally used for the first smoke test.
                // Ahriman's beam is a direct LOS damage placeholder, not yet a projectile/spell.
                mob.doHurtTarget(committedTarget);
            }
            if (elapsed >= kind.attackDuration) {
                committedTarget = null;
                mob.setPackAttacking(false);
                cooldown = 12;
            }
            return;
        }

        if (!valid(target)) return;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (inRange(target)) {
            mob.getNavigation().stop();
            if (cooldown <= 0) {
                committedTarget = target;
                elapsed = 0;
                mob.setPackAttacking(true);
                mob.playAction(kind.primaryAttack);
            }
        } else if (--repath <= 0) {
            repath = 10;
            mob.getNavigation().moveTo(target, 1.0);
        }
    }
}
