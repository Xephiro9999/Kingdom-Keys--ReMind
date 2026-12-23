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
        int duration = sleepDuration(tier, casterMagicStat(caster));

        Party party = WorldData.get(level.getServer()).getPartyFromMember(caster.getUUID());

        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class,
                caster.getBoundingBox().inflate(radius),
                target -> target.isAlive() && target != caster && target != player
        )) {
            if (!canSleep(caster, target, party, radius)) {
                continue;
            }

            target.addEffect(new MobEffectInstance(
                    ModMobEffectsRM.SLEEP, duration, tier, false, false, true
            ), caster);
        }

        caster.swing(InteractionHand.MAIN_HAND);
        playSleepRing(level, caster, radius, tier);
    }

    private static int sleepDuration(int tier, float magic) {
        double baseSeconds = 2.0D + 0.5D * tier;
        float power = Float.isFinite(magic) ? Math.max(0.0F, magic) : 0.0F;
        return (int) Math.min(Integer.MAX_VALUE, Math.round((baseSeconds + power * 0.1D) * 20.0D));
    }

    private static boolean canSleep(LivingEntity caster, LivingEntity target, Party party, double radius) {
        if (caster.distanceToSqr(target) > radius * radius
                || target instanceof ArmorStand || target.getType().is(SLEEP_IMMUNE)) {
            return false;
        }
        if (target instanceof Player other && other.isSpectator()) {
            return false;
        }

        // Sleep always excludes party members, even when friendly fire is enabled.
        return (party == null || party.getMember(target.getUUID()) == null) && !caster.isAlliedTo(target);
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
