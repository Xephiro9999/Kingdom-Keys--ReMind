package online.remind.remind.magic;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import online.kingdomkeys.kingdomkeys.magic.Magic;
import online.remind.remind.ability.ModAbilitiesRM;
import online.remind.remind.client.sound.ModSoundsRM;
import online.remind.remind.entity.magic.RuinEntity;

public class magicRuin extends Magic {
    public magicRuin(ResourceLocation registryName, boolean hasToSelect, int tier, ResourceLocation gmAbility) {
        super(registryName, hasToSelect, gmAbility);
        setTier(tier);
    }

    @Override
    public boolean isProjectile() {
        return true;
    }

    @Override
    public void magicUse(LivingEntity player, LivingEntity caster, float fullMPBlastMult, LivingEntity lockOnTarget) {
        float dmgMult = getDamageMult() + abilityStacks(caster, ModAbilitiesRM.DARKNESS_BOOST) * 0.2F;
        dmgMult *= fullMPBlastMult;

        int tier = getTier();
        if (tier < 0 || tier > 2) {
            return;
        }

        float damage = switch (tier) {
            case 1 -> dmgMult * 1.5F;
            case 2 -> dmgMult * 2.5F;
            default -> dmgMult;
        };

        ThrowableProjectile ruin = new RuinEntity(player.level(), player, damage, tier + 2);
        player.level().addFreshEntity(ruin);
        ruin.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 2F, 0);
    }

    @Override
    public void playMagicCastSound(LivingEntity player, LivingEntity caster) {
        player.level().playSound(null, player.blockPosition(), ModSoundsRM.RUIN.get(), SoundSource.PLAYERS, 1F, 1F);
    }
}
