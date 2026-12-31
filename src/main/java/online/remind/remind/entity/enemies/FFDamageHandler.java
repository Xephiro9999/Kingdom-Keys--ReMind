package online.remind.remind.entity.enemies;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.entity.enemies.data.MonsterDefenseLoader;
import online.remind.remind.reactioncommands.TriggerRC;
import online.remind.remind.sephiroth.Sephiroth;

@EventBusSubscriber(
        modid = KingdomKeysReMind.MODID,
        bus = EventBusSubscriber.Bus.GAME
)
public class FFDamageHandler {

    private static final int BOMB_DEF = 30;
    private static final int GRENADE_DEF = 40;
    private static final int VOLCANO_DEF = 50;
    // Flans already resist 95% of damage outside their elemental weakness.
    private static final int FLAN_DEF = 10;
    private static final int IRON_GIANT_DEF = 75;
    private static final int CACTUAR_DEF = 20;
    private static final int JUMBO_CACTUAR_DEF = 40;
    private static final int TONBERRY_DEF = 50;
    private static final int TONBERRY_KING_DEF = 80;

    /*
     * This runs late so it sees the final damage after other systems,
     * including Kingdom Keys / Keyblade damage changes.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEnemyDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }

        DamageSource source = event.getSource();

        /*
         * Do not mess with /kill, void, admin-kill style damage, etc.
         */
        if (source != null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }

        float damage = event.getNewDamage();

        if (damage <= 0.0F) {
            return;
        }

        int defense;

        if (event.getEntity() instanceof PackEnemyEntity enemy) {
            defense = enemy.kind().getDefense();
        } else if (event.getEntity() instanceof BombEntity bomb) {
            if (bomb.isVolcano()) {
                defense = MonsterDefenseLoader.getDefense("volcano", VOLCANO_DEF);
            } else if (bomb.isGrenade()) {
                defense = MonsterDefenseLoader.getDefense("grenade", GRENADE_DEF);
            } else {
                defense = MonsterDefenseLoader.getDefense("bomb", BOMB_DEF);
            }
        } else if (event.getEntity() instanceof FlanEntity flan) {
            defense = MonsterDefenseLoader.getDefense(flan.getVariantName(),
                    MonsterDefenseLoader.getDefense("flan", FLAN_DEF));
        } else if (event.getEntity() instanceof IronGiantEntity) {
            defense = MonsterDefenseLoader.getDefense("iron_giant", IRON_GIANT_DEF);
        } else if (event.getEntity() instanceof CactuarEntity cactuar) {
            if (cactuar.isJumbo()) {
                defense = MonsterDefenseLoader.getDefense("jumbo_cactuar", JUMBO_CACTUAR_DEF);
            } else {
                defense = MonsterDefenseLoader.getDefense("cactuar", CACTUAR_DEF);
            }
        } else if (event.getEntity() instanceof TonberryKingEntity) {
            defense = MonsterDefenseLoader.getDefense("tonberry_king", TONBERRY_KING_DEF);
        } else if (event.getEntity() instanceof TonberryEntity) {
            defense = MonsterDefenseLoader.getDefense("tonberry", TONBERRY_DEF);
        } else if (event.getEntity() instanceof Sephiroth){
            defense = 4600;
        } else {
            return;
        }

        // Trigger bonuses already reflect the original hit's DEF reduction.
        if (defense > 0 && !TriggerRC.isTriggerDamage(source, event.getEntity())) {
            damage = EnemyKind.applyDefense(damage, defense);
        }

        // Most entities apply their overrides inside hurt(), before vanilla damage.
        // These use late damage handling so existing caps and Trigger behavior survive.
        boolean trigger = TriggerRC.isTriggerDamage(source, event.getEntity());
        Float factor = null;
        if (!trigger) {
            if (event.getEntity() instanceof BehemothEntity) {
                factor = MonsterDefenseLoader.override("behemoth", source);
            } else if (event.getEntity() instanceof TonberryEntity tonberry) {
                factor = MonsterDefenseLoader.override(
                        tonberry instanceof TonberryKingEntity ? "tonberry_king" : "tonberry", source);
            } else if (event.getEntity() instanceof CactuarEntity cactuar) {
                factor = MonsterDefenseLoader.override(
                        cactuar.isJumbo() ? "jumbo_cactuar" : "cactuar", source);
            }
        }

        if (factor != null && factor <= 0.0F) {
            event.setNewDamage(0.0F);
            return;
        }
        if (factor != null) damage *= factor;

        if (event.getEntity() instanceof CactuarEntity cactuar) {
            if (factor == null) {
                damage = handleCactuarDamage(cactuar, source, damage);
            } else if (cactuar.isJumbo()) {
                damage = Math.min(damage, isKKWaterDamage(source) ? 140.0F : 35.0F);
            }
            damage = Math.max(1.0F, damage);
        } else if (event.getEntity() instanceof TonberryKingEntity king) {
            // King extends Tonberry, so it must be checked first.
            damage = Math.max(1.0F, handleTonberryKingDamage(king, source, damage));
        } else if (event.getEntity() instanceof TonberryEntity tonberry) {
            damage = Math.max(1.0F, handleTonberryDamage(tonberry, source, damage));
        }

        event.setNewDamage(damage);
    }

    private static float handleCactuarDamage(CactuarEntity cactuar, DamageSource source, float damage) {
        boolean waterDamage = isKKWaterDamage(source);

        if (cactuar.isJumbo()) {
            return handleJumboCactuarDamage(damage, waterDamage);
        }

        return handleNormalCactuarDamage(damage, waterDamage);
    }

    private static float handleNormalCactuarDamage(float damage, boolean waterDamage) {
        if (waterDamage) {
            damage *= 2.25F;
        } else {
            damage *= 1.25F;
        }

        return damage;
    }

    private static float handleJumboCactuarDamage(float damage, boolean waterDamage) {
        if (waterDamage) {
            /*
             * Water is the weakness.
             * Still capped so the boss cannot be deleted by one huge Keyblade hit.
             */
            damage *= 1.75F;
            damage = Math.min(damage, 140.0F);
        } else {
            /*
             * Jumbo heavily resists non-Water damage.
             */
            damage *= 0.35F;
            damage = Math.min(damage, 35.0F);
        }

        return damage;
    }

    private static float handleTonberryDamage(TonberryEntity tonberry, DamageSource source, float damage) {
        /*
         * Tonberry should be tanky and scary.
         *
         * This makes huge Kingdom Keys / Keyblade burst hits not delete it instantly.
         * Normal Tonberry still takes more damage than Tonberry King.
         */
        damage *= 0.45F;
        damage = Math.min(damage, 65.0F);

        return damage;
    }

    private static float handleTonberryKingDamage(TonberryKingEntity tonberryKing, DamageSource source, float damage) {
        /*
         * Tonberry King is a triggered boss.
         *
         * With 2500+ HP, this makes the fight last long enough for mechanics:
         * - slow approach
         * - stab wind-up
         * - Everyone's Grudge counter
         * - boss reward pacing
         */
        damage *= 0.3F;
        damage = Math.min(damage, 55.0F);

        return damage;
    }

    private static boolean isKKWaterDamage(DamageSource source) {
        if (source == null) {
            return false;
        }

        ResourceKey<DamageType> key = source.typeHolder().unwrapKey().orElse(null);

        if (key == null) {
            return false;
        }

        ResourceLocation location = key.location();

        String namespace = location.getNamespace();
        String path = location.getPath();

        return ("kingdomkeys".equals(namespace) || "kkremind".equals(namespace))
                && path.contains("water");
    }
}