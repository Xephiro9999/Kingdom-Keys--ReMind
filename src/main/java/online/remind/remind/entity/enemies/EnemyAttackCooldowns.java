package online.remind.remind.entity.enemies;

import net.minecraft.util.RandomSource;

import java.util.EnumMap;

/** One instance per combat goal. Move cooldowns start at windup, recovery starts at stop. */
final class EnemyAttackCooldowns<A extends Enum<A>> {

    private final EnumMap<A, Integer> readyTicks;
    private final int minRecoveryTicks;
    private final int recoveryChoices;

    private int nextAttackTick;

    EnemyAttackCooldowns(Class<A> type, int minRecoveryTicks, int maxRecoveryTicks) {
        this.readyTicks = new EnumMap<>(type);
        this.minRecoveryTicks = minRecoveryTicks;
        this.recoveryChoices = maxRecoveryTicks - minRecoveryTicks + 1;
    }

    boolean hasRecovered(int tick) {
        return tick >= this.nextAttackTick;
    }

    boolean isReady(A attack, int tick) {
        return tick >= this.readyTicks.getOrDefault(attack, 0);
    }

    void start(A attack, int tick, int cooldownTicks) {
        this.readyTicks.put(attack, tick + cooldownTicks);
    }

    void beginRecovery(int tick, RandomSource random) {
        this.nextAttackTick = tick + this.minRecoveryTicks + random.nextInt(this.recoveryChoices);
    }
}
