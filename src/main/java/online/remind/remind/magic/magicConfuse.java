package online.remind.remind.magic;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import online.kingdomkeys.kingdomkeys.data.WorldData;
import online.kingdomkeys.kingdomkeys.lib.Party;
import online.kingdomkeys.kingdomkeys.magic.Magic;
import online.remind.remind.client.sound.ModSoundsRM;
import online.remind.remind.effect.ModMobEffectsRM;

import java.util.List;

public class magicConfuse extends Magic {
    public magicConfuse(ResourceLocation registryName, boolean hasToSelect, int tier, ResourceLocation gmAbility) {
        super(registryName, hasToSelect, null);
        setTier(tier);
    }

    @Override
    public void magicUse(LivingEntity player, LivingEntity caster, float fullMPBlastMult, LivingEntity lockOnTarget) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        float radius = 3 + getTier();
        List<Entity> list = player.level().getEntities(player, player.getBoundingBox().inflate(radius, radius, radius));
        Party casterParty = WorldData.get(serverLevel.getServer()).getPartyFromMember(player.getUUID());

        int time = switch (getTier()) {
            case 0 -> 100;
            case 1 -> 120;
            case 2 -> 140;
            default -> 100;
        };

        if (list.isEmpty()) {
            return;
        }

        for (Entity entity : list) {
            if (!(entity instanceof LivingEntity target) || target == player || target == caster) {
                continue;
            }
            if (casterParty != null && !casterParty.getFriendlyFire()
                    && casterParty.getMember(target.getUUID()) != null) {
                continue;
            }

            target.addEffect(new MobEffectInstance(ModMobEffectsRM.CONFUSE, time, getTier(), false, false, false));
        }

        player.swing(InteractionHand.MAIN_HAND);
        drawRing(serverLevel, player, radius);
    }

    private static void drawRing(ServerLevel level, LivingEntity player, float radius) {
        int count = 40;
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * i / count;
            double x = player.getX() + Math.cos(angle) * radius;
            double z = player.getZ() + Math.sin(angle) * radius;
            double y = player.getY() + (1.0 + player.getRandom().nextDouble() * 0.5);

            level.sendParticles(ParticleTypes.CHERRY_LEAVES.getType(), x, y, z, 0, 0.02, 0, 0, 1.0D);
            level.sendParticles(ParticleTypes.EFFECT.getType(), x, y, z, 0, 0.02, 0, 0, 0);
        }
    }

    @Override
    public void playMagicCastSound(LivingEntity player, LivingEntity caster) {
        player.level().playSound(null, player.blockPosition(), ModSoundsRM.CONFUSE.get(), SoundSource.PLAYERS, 1F, 1F);
    }
}
