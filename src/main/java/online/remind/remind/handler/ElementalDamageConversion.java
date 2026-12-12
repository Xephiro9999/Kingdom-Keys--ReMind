package online.remind.remind.handler;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import online.kingdomkeys.kingdomkeys.lib.DamageCalculation;
import online.kingdomkeys.kingdomkeys.integration.epicfight.EpicFightUtils;
import online.kingdomkeys.kingdomkeys.item.KeybladeItem;
import online.kingdomkeys.kingdomkeys.item.organization.IOrgWeapon;
import online.kingdomkeys.kingdomkeys.util.Utils;
import online.kingdomkeys.kingdomkeys.driveform.ModDriveForms;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.kingdomkeys.kingdomkeys.ability.ModAbilities;
import online.kingdomkeys.kingdomkeys.data.PlayerData;

public final class ElementalDamageConversion {
    private ElementalDamageConversion() {}
    private static final ThreadLocal<Boolean> CONVERTING = new ThreadLocal<>();

    // Re:Mind uses 15% per Fire Boost in its existing custom fire attacks.
    // Set to 0 if your Kingdom Keys version already applies this to generic Fire hits.
    private static final float FIRE_BOOST_PER_STACK = 0.15F;
    private static final boolean DEBUG = false;

    public static boolean isConverting() {
        return Boolean.TRUE.equals(CONVERTING.get());
    }

    // Mirrors the weapon calculation in KK EntityEvents.hitEntity.
    // At hurt HEAD the vanilla amount has not yet passed target mitigation.
    public static float calculateMeleeDamage(ServerPlayer attacker, DamageSource source, float rawAmount) {
        PlayerData data = PlayerData.get(attacker);
        if (data == null) return rawAmount;
        if (data.isFormActive(ModDriveForms.ANTI)) return data.getStrength(true);
        ItemStack weapon = Utils.getWeaponDamageStack(source, attacker);
        if (weapon == null || weapon.isEmpty()) return rawAmount;
        float strengthDamage;
        if (weapon.getItem() instanceof KeybladeItem) {
            strengthDamage = DamageCalculation.getKBStrengthDamage(attacker, weapon);
        } else if (weapon.getItem() instanceof IOrgWeapon) {
            strengthDamage = DamageCalculation.getOrgStrengthDamage(attacker, weapon);
        } else {
            return rawAmount;
        }
        strengthDamage *= EpicFightUtils.getCritMulti(attacker);
        return (rawAmount - 1.0F) + strengthDamage * attacker.getAttackStrengthScale(0);
    }

    public static boolean hurtAsFire(ServerPlayer attacker, LivingEntity target, float amount) {
        if (isConverting() || !Float.isFinite(amount) || amount <= 0) return false;
        PlayerData data = PlayerData.get(attacker);
        int boosts = data == null ? 0 : Math.max(0, data.getNumberOfAbilitiesEquipped(ModAbilities.FIRE_BOOST));
        float boosted = amount * (1.0F + boosts * FIRE_BOOST_PER_STACK);
        if (!Float.isFinite(boosted)) return false;
        if (DEBUG) attacker.sendSystemMessage(Component.literal(
                "[Flame Mirage] Fire Boost stacks: " + boosts + " | Multiplier: "
                        + (1.0F + boosts * FIRE_BOOST_PER_STACK) + " | Sent Fire damage: " + boosted));

        // Reuse the KK registered Fire type, explicitly preserving attacker attribution.
        DamageSource elemental = KKDamageTypes.getElementalDamage(KKDamageTypes.FIRE, target, null);
        DamageSource fire = new DamageSource(elemental.typeHolder(), attacker, attacker);
        CONVERTING.set(true);
        try {
            return target.hurt(fire, boosted);
        } finally {
            CONVERTING.remove();
        }
    }
}
