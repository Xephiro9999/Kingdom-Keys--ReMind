package online.remind.remind.entity.enemies;

/**
 * Temporary gameplay balance for initial visual/AI testing.
 * Durations and impact ticks come from the approved asset manifest.
 * Special spells and Kingdom Keys scaling can be added later.
 */
public enum EnemyKind {
    BITE_BUG("bite_bug", 1.0F, 1.75F, true, 48, 5, 1, .25, 4, 0x435B91, 0x9684B3,
            "fly", "bite", 7, 13, 3.0, 19, "bite", "dive"),
    TOUCH_ME("touch_me", .95F, 1.65F, false, 60, 6, 2, .21, 5, 0x66753D, 0x519E88,
            "hop", "tongue_attack", 8, 16, 3.0, 21, "tongue_attack", "spellcast"),
    COEURL("coeurl", 1.65F, 1.6F, false, 180, 12, 4, .32, 12, 0xB29A63, 0x4C433F,
            "run", "claw_swipe", 9, 16, 3.8, 26, "claw_swipe", "pounce", "thunder_charge"),
    AHRIMAN("ahriman", 1.15F, 1.8F, true, 220, 14, 5, .25, 14, 0x4D405E, 0x96AED4,
            "fly", "eye_beam", 16, 25, 9.0, 21, "eye_beam", "spellcast"),
    MALBORO("malboro", 5.1F, 5.8F, false, 480, 22, 8, .17, 25, 0x526C39, 0xAA9561,
            "walk", "bite", 13, 24, 8.4, 35, "vine_swipe", "bite", "breath"),
    BEHEMOTH("behemoth", 5.8F, 5.5F, false, 700, 28, 10, .24, 35, 0x594365, 0xBAA5AB,
            "run", "claw_swipe", 15, 25, 9.0, 40, "claw_swipe", "charge", "ground_slam", "roar", "spellcast");

    public final String id;
    public final float width, height;
    public final boolean flying;
    public final double hp, damage, armor, speed;
    public final int xp, eggBase, eggSpots;
    public final String movement, primaryAttack;
    public final int impactTick, attackDuration, deathDuration;
    public final double range;
    public final String[] actionAnimations;

    EnemyKind(String id, float width, float height, boolean flying, double hp, double damage,
              double armor, double speed, int xp, int eggBase, int eggSpots, String movement,
              String primaryAttack, int impactTick, int attackDuration, double range,
              int deathDuration, String... actionAnimations) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.flying = flying;
        this.hp = hp;
        this.damage = damage;
        this.armor = armor;
        this.speed = speed;
        this.xp = xp;
        this.eggBase = eggBase;
        this.eggSpots = eggSpots;
        this.movement = movement;
        this.primaryAttack = primaryAttack;
        this.impactTick = impactTick;
        this.attackDuration = attackDuration;
        this.range = range;
        this.deathDuration = deathDuration;
        this.actionAnimations = actionAnimations;
    }
}
