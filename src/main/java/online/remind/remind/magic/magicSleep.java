package online.remind.remind.magic;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import online.kingdomkeys.kingdomkeys.data.WorldData;
import online.kingdomkeys.kingdomkeys.lib.Party;
import online.kingdomkeys.kingdomkeys.magic.Magic;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.client.sound.ModSoundsRM;
import online.remind.remind.effect.ModMobEffectsRM;

public final class magicSleep extends Magic {
    public static final TagKey<EntityType<?>> SLEEP_IMMUNE = TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID, "sleep_immune")
    );

    public magicSleep(ResourceLocation registryName, boolean hasToSelect, int tier, ResourceLocation gmAbility) {
        super(registryName, hasToSelect, gmAbility);
        setTier(tier);
    }

    @Override
    public void magicUse(LivingEntity player, LivingEntity caster, float fullMPBlastMult, LivingEntity lockOnTarget) {
        if (!(caster.level() instanceof ServerLevel level) || !caster.isAlive()) {
            return;
        }

        int tier = Math.clamp(getTier(), 0, 2);
        double radius = 3.0D * (tier + 1);
        double baseSeconds = 2.0D + 0.5D * tier;
        float magic = casterMagicStat(caster);
        if (!Float.isFinite(magic)) {
            magic = 0.0F;
        }

        // 2/2.5/3 seconds + 0.1 seconds per MAG point.
        int duration = (int) Math.min(Integer.MAX_VALUE,
                Math.round((baseSeconds + Math.max(0.0F, magic) * 0.1D) * 20.0D));

        Party party = WorldData.get(level.getServer()).getPartyFromMember(caster.getUUID());

        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class,
                caster.getBoundingBox().inflate(radius),
                target -> target.isAlive() && target != caster && target != player
        )) {
            // A spherical rather than cubical area of effect.
            if (caster.distanceToSqr(target) > radius * radius) {
                continue;
            }
            if (target instanceof ArmorStand || target.getType().is(SLEEP_IMMUNE)) {
                continue;
            }
            if (target instanceof Player other && other.isSpectator()) {
                continue;
            }
            // Sleep is intentionally non-friendly-fire, even for parties with PvP enabled.
            if (party != null && party.getMember(target.getUUID()) != null) {
                continue;
            }
            if (caster.isAlliedTo(target)) {
                continue;
            }

            target.addEffect(new MobEffectInstance(
                    ModMobEffectsRM.SLEEP, duration, tier, false, false, true
            ), caster);
        }

        caster.swing(InteractionHand.MAIN_HAND);
        playSleepRing(level, caster, radius, tier);
    }

    private static void playSleepRing(ServerLevel level, LivingEntity caster, double radius, int tier) {
        int count = 36 + tier * 12;
        for (int i = 0; i < count; i++) {
            double angle = 2.0D * Math.PI * i / count;
            double x = caster.getX() + Math.cos(angle) * radius;
            double z = caster.getZ() + Math.sin(angle) * radius;
            level.sendParticles(
                    ParticleTypes.WITCH, x, caster.getY() + 0.5D, z,
                    2, 0.08D, 0.12D, 0.08D, 0.0D
            );
            if (i % 3 == 0) {
                level.sendParticles(
                        ParticleTypes.END_ROD, x, caster.getY() + 0.65D, z,
                        1, 0.03D, 0.08D, 0.03D, 0.0D
                );
            }
        }
        level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.0F, 0.95F + tier * 0.12F);
    }

    @Override
    public void playMagicCastSound(LivingEntity player, LivingEntity caster) {
        caster.level().playSound(null, caster.blockPosition(), ModSoundsRM.PLAYER_CAST.get(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
