package online.remind.remind.magic;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import online.kingdomkeys.kingdomkeys.magic.Magic;
import online.remind.remind.ability.ModAbilitiesRM;
import online.remind.remind.client.sound.ModSoundsRM;
import online.remind.remind.entity.magic.HolyEntity;

public class magicHoly extends Magic {
    public magicHoly(ResourceLocation registryName, boolean hasToSelect, int tier, ResourceLocation gmAbility) {
        super(registryName, hasToSelect, gmAbility);
        setTier(tier);
    }

    @Override
    public boolean isProjectile() {
        return true;
    }

    @Override
    public void magicUse(LivingEntity player, LivingEntity caster, float fullMPBlastMult, LivingEntity lockOnTarget) {
        float dmgMult = getDamageMult() + abilityStacks(caster, ModAbilitiesRM.LIGHT_BOOST) * 0.2F;
        dmgMult *= fullMPBlastMult;

        int tier = getTier();
        if (tier < 0 || tier > 2) {
            return;
        }

        int spread = tier + 1;
        for (int offset = -spread; offset <= spread; offset++) {
            HolyEntity holy = new HolyEntity(player.level(), caster, offset, dmgMult);
            holy.setCaster(player.getDisplayName().getString());
            player.level().addFreshEntity(holy);
        }

    }

    @Override
    public void playMagicCastSound(LivingEntity player, LivingEntity caster) {
        player.level().playSound(null, player.blockPosition(), ModSoundsRM.HOLY.get(), SoundSource.PLAYERS, 1F, 1F);
    }
}
