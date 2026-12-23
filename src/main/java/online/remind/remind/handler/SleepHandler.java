package online.remind.remind.handler;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import online.kingdomkeys.kingdomkeys.api.event.ItemUseEvent;
import online.kingdomkeys.kingdomkeys.api.event.LimitCastEvent;
import online.kingdomkeys.kingdomkeys.api.event.MagicSpellCastEvent;
import online.kingdomkeys.kingdomkeys.api.event.ReactionCommandCastEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.effect.ModMobEffectsRM;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID)
public final class SleepHandler {
    private SleepHandler() {}

    public static boolean isAsleep(LivingEntity entity) {
        return entity != null && entity.hasEffect(ModMobEffectsRM.SLEEP);
    }

    public static float damageMultiplier(int amplifier) {
        return switch (amplifier) {
            case 0 -> 1.25F;
            case 1 -> 1.50F;
            default -> 2.00F;
        };
    }

    // Both client prediction and the server stop movement.
    public static void stopMotion(LivingEntity entity) {
        if (entity.getDeltaMovement().lengthSqr() > 0.0D) {
            entity.setDeltaMovement(Vec3.ZERO);
            if (!entity.level().isClientSide()) {
                entity.hurtMarked = true;
            }
        }
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living) || !isAsleep(living)) {
            return;
        }

        stopMotion(living);
        if (living.isUsingItem()) {
            living.stopUsingItem();
        }

        if (!(living.level() instanceof ServerLevel level)) {
            return;
        }

        if (living instanceof Mob mob) {
            mob.getNavigation().stop();
            if (mob.getTarget() != null) {
                mob.setTarget(null);
            }
        }

        // No custom particle or animation dependency.
        if (living.tickCount % 12 == 0) {
            double y = living.getY() + living.getBbHeight() + 0.18D;
            level.sendParticles(
                    ParticleTypes.WITCH, living.getX(), y, living.getZ(),
                    3, 0.18D, 0.10D, 0.18D, 0.015D
            );
            level.sendParticles(
                    ParticleTypes.END_ROD, living.getX(), y + 0.2D, living.getZ(),
                    1, 0.12D, 0.05D, 0.12D, 0.015D
            );
        }
    }

    // Block ordinary attacks before Kingdom Keys' attack side effects run.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        if (isAsleep(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // Also block damage attributed to sleeping mobs/players (including scripted attacks).
    // Leave self/environmental damage alone so it can still wake the sleeper.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onOutgoingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;

        LivingEntity attacker = StatusDamage.attacker(event.getSource());
        if (attacker != null
                && attacker != event.getEntity()
                && isAsleep(attacker)) {
            event.setCanceled(true);
        }
    }

    // Run after Kingdom Keys has computed STR/MAG, boosts and its damage modifiers.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void amplifyDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide()) return;

        MobEffectInstance sleep = event.getEntity().getEffect(ModMobEffectsRM.SLEEP);
        float damage = event.getNewDamage();
        if (sleep == null || !Float.isFinite(damage) || damage <= 0.0F) return;

        float boosted = damage * damageMultiplier(sleep.getAmplifier());
        if (Float.isFinite(boosted)) {
            event.setNewDamage(boosted);
        }
    }

    // Consume the status only after a hit actually removes health or absorption.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void wakeOnDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || !isAsleep(target)) return;

        if (!(event.getNewDamage() > 0.0F)
                && !(event.getReduction(DamageContainer.Reduction.ABSORPTION) > 0.0F)) {
            return;
        }

        target.removeEffect(ModMobEffectsRM.SLEEP);

        if (target.isAlive()) {
            level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK,
                    SoundSource.NEUTRAL, 0.6F, 1.4F);
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    target.getX(), target.getY() + target.getBbHeight() * 0.65D, target.getZ(),
                    8, 0.22D, 0.25D, 0.22D, 0.03D
            );
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMagic(MagicSpellCastEvent event) {
        if (isAsleep(event.getCaster())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onReactionCommand(ReactionCommandCastEvent event) {
        if (isAsleep(event.getCaster())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLimit(LimitCastEvent event) {
        if (isAsleep(event.getCaster())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onKKItemUse(ItemUseEvent event) {
        if (isAsleep(event.getCaster())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onItemUseStart(LivingEntityUseItemEvent.Start event) {
        if (isAsleep(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isAsleep(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isAsleep(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isAsleep(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isAsleep(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (isAsleep(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
