package online.remind.remind.magic;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import online.kingdomkeys.kingdomkeys.magic.Magic;
import online.remind.remind.ability.ModAbilitiesRM;
import online.remind.remind.client.sound.ModSoundsRM;
import online.remind.remind.entity.magic.CometEntity;
import online.remind.remind.entity.magic.MeteorEntity;

public class magicComet extends Magic {
    public magicComet(ResourceLocation registryName, boolean hasToSelect, int tier, ResourceLocation gmAbility) {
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

        switch (getTier()) {
            case 0 -> {
                ThrowableProjectile comet = new CometEntity(
                        player.level(), player, dmgMult, 2, 0, 0, player.getYRot(), 0, false
                );
                comet.setOwner(caster);
                comet.setPos(player.getX(), player.getY() + 1.8F, player.getZ());
                player.level().addFreshEntity(comet);
                comet.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.5F, 0);
            }
            case 1 -> {
                MeteorEntity meteor = new MeteorEntity(player.level(), player, dmgMult, lockOnTarget);
                meteor.setOwner(caster);
                meteor.setPos(player.getX(), player.getY() + 1.8F, player.getZ());
                player.level().addFreshEntity(meteor);
            }
        }

    }

    @Override
    public void playMagicCastSound(LivingEntity player, LivingEntity caster) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundsRM.PLAYER_CAST.get(), SoundSource.PLAYERS, 1F, 1F);
    }
}
