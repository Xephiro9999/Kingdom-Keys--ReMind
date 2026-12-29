package online.remind.remind.entity.enemies;

import online.remind.remind.entity.enemies.data.MonsterDefenseLoader;

public enum EnemyKind {

    BITE_BUG(
            "bite_bug", 1.0F, 1.75F, true,
            48, 5, 1, 20, 0.25D, 4,
            0x435B91, 0x9684B3,
            "fly", "bite", 7, 13, 3.0D, 19,
            "bite", "dive"
    ),

    TOUCH_ME(
            "touch_me", 0.95F, 1.65F, false,
            60, 6, 2, 25, 0.21D, 5,
            0x66753D, 0x519E88,
            "hop", "tongue_attack", 8, 16, 3.0D, 21,
            "tongue_attack", "spellcast"
    ),

    COEURL(
            "coeurl", 1.65F, 1.6F, false,
            180, 12, 4, 40, 0.32D, 12,
            0xB29A63, 0x4C433F,
            "run", "claw_swipe", 9, 16, 3.8D, 26,
            "claw_swipe", "pounce", "thunder_charge"
    ),

    AHRIMAN(
            "ahriman", 1.15F, 1.8F, true,
            220, 14, 5, 50, 0.25D, 14,
            0x4D405E, 0x96AED4,
            "fly", "eye_beam", 16, 25, 9.0D, 21,
            "eye_beam", "spellcast"
    ),

    MALBORO(
            "malboro", 5.1F, 5.8F, false,
            480, 22, 8, 75, 0.17D, 25,
            0x526C39, 0xAA9561,
            "walk", "bite", 13, 24, 8.4D, 35,
            "vine_swipe", "bite", "breath"
    ),

    BEHEMOTH(
            "behemoth", 5.8F, 5.5F, false,
            700, 28, 10, 100, 0.24D, 35,
            0x594365, 0xBAA5AB,
            "run", "claw_swipe", 15, 25, 9.0D, 40,
            "claw_swipe", "charge", "ground_slam", "roar", "spellcast"
    );

    public final String id;
    public final float width;
    public final float height;
    public final boolean flying;
    public final double hp;
    public final double damage;
    public final double armor;
    public final int defense;

    // Data-driven Defense Stats
    public int getDefense() {
        return MonsterDefenseLoader.getDefense(id, defense);
    }

    // 100 DEF halves incoming damage.
    public float applyDefense(float damage) {
        return applyDefense(damage, getDefense());
    }

    public static float applyDefense(float damage, int defense) {
        return damage * (100.0F / (100.0F + defense));
    }

    public final double speed;
    public final int xp;
    public final int eggBase;
    public final int eggSpots;
    public final String movement;
    public final String primaryAttack;
    public final int impactTick;
    public final int attackDuration;
    public final int deathDuration;
    public final double range;
    public final String[] actionAnimations;

    EnemyKind(
            String id,
            float width,
            float height,
            boolean flying,
            double hp,
            double damage,
            double armor,
            int defense,
            double speed,
            int xp,
            int eggBase,
            int eggSpots,
            String movement,
            String primaryAttack,
            int impactTick,
            int attackDuration,
            double range,
            int deathDuration,
            String... actionAnimations
    ) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.flying = flying;
        this.hp = hp;
        this.damage = damage;
        this.armor = armor;
        this.defense = defense;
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
