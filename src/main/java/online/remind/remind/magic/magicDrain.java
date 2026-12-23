package online.remind.remind.magic;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import online.kingdomkeys.kingdomkeys.magic.Magic;
import online.remind.remind.client.sound.ModSoundsRM;
import online.remind.remind.entity.magic.DrainEntity;

public class magicDrain extends Magic {
    public magicDrain(ResourceLocation registryName, boolean hasToSelect, int tier, ResourceLocation gmAbility) {
        super(registryName, hasToSelect, gmAbility);
        setTier(tier);
    }

    @Override
    public boolean isProjectile() {
        return true;
    }

    @Override
    public void magicUse(LivingEntity player, LivingEntity caster, float fullMPBlastMult, LivingEntity lockOnEntity) {
        float hpTaken = getDamageMult();
        hpTaken *= fullMPBlastMult;

        lockOnEntity = getMagicLockOn() ? lockOnEntity : null;
        caster.swing(InteractionHand.MAIN_HAND);

        int tier = getTier();
        if (tier < 0 || tier > 2) {
            return;
        }

        float speed = 2.0F + tier * 0.5F;
        ThrowableProjectile projectile = new DrainEntity(player.level(), player, hpTaken, lockOnEntity);
        player.level().addFreshEntity(projectile);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, speed, 0);
    }

    @Override
    public void playMagicCastSound(LivingEntity player, LivingEntity caster) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundsRM.DRAIN.get(), SoundSource.PLAYERS, 1F, 1F);
    }
}
