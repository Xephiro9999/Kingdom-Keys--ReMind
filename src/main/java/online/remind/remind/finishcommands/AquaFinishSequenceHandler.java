package online.remind.remind.finishcommands;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import online.kingdomkeys.kingdomkeys.data.WorldData;
import online.kingdomkeys.kingdomkeys.lib.Party;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.handler.ScriptedAttackDamageHandler;
import online.remind.remind.integration.AquaFinishEfmBridge;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class AquaFinishSequenceHandler {
    private AquaFinishSequenceHandler() {}

    // Amplifier 3 is reserved for Aqua. Terra=1 and Ventus=2.
    private static final int LOCK_AMPLIFIER = 3;
    private static final int LOCK_TICKS = 56;
    private static final int CAST_TICK = 1;
    private static final int RELEASE_ANIMATION_TICK = 14;
    private static final int IMPACT_TICK = 18;
    private static final int LAST_ORB_TICK = 28;
    private static final int END_TICK = 36;
    private static final long EFM_RECOVERY_TICKS = 12L;
    private static final int ORB_COUNT = 6;
    private static final double RADIUS = 4.5D;
    private static final float DAMAGE_MULTIPLIER = 1.20F;
    private static final boolean DEBUG = false;

    private static final DustParticleOptions BLUE = new DustParticleOptions(
            new Vector3f(0.30F, 0.75F, 1.0F), 1.65F);
    private static final DustParticleOptions PALE = new DustParticleOptions(
            new Vector3f(0.63F, 0.91F, 1.0F), 1.45F);

    private static final Map<UUID, State> ACTIVE = new HashMap<>();
    private static final Map<UUID, Tail> TAILS = new HashMap<>();

    private static final class State {
        final ResourceKey<Level> dimension;
        final float damage;
        final boolean efm;
        int tick;

        State(ServerPlayer player, float baseDamage) {
            dimension = player.level().dimension();
            damage = Math.max(1.0F, baseDamage);
            efm = AquaFinishEfmBridge.isEpicFightCombatMode(player);
        }
    }

    private record Tail(ResourceKey<Level> dimension, long expiry) {}

    public static boolean start(ServerPlayer player, LivingEntity selectedTarget, float baseDamage) {
        if (player == null || player.getServer() == null || !player.isAlive()
                || player.isRemoved() || player.isSpectator()
                || ACTIVE.containsKey(player.getUUID())
                || player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)) return false;

        // selectedTarget is accepted for compatibility with the common Finish API;
        // Aqua's finisher is a centered area attack, not a single-target lock-on.
        State state = new State(player, baseDamage);
        TAILS.remove(player.getUUID());
        ACTIVE.put(player.getUUID(), state);
        player.addEffect(new MobEffectInstance(
                ModMobEffectsRM.RM_ANIMATION_LOCK,
                LOCK_TICKS, LOCK_AMPLIFIER, false, false, false));
        if (DEBUG) player.sendSystemMessage(Component.literal(
                "[Aqua Finish] Started; EFM=" + state.efm));
        return true;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        Tail tail = TAILS.get(player.getUUID());
        if (tail != null && (tail.dimension() != player.level().dimension()
                || player.serverLevel().getGameTime() >= tail.expiry()
                || !AquaFinishEfmBridge.isEpicFightCombatMode(player))) {
            TAILS.remove(player.getUUID());
        }

        State state = ACTIVE.get(player.getUUID());
        if (state == null) return;
        if (!player.isAlive() || player.isRemoved()
                || player.level().dimension() != state.dimension
                || !player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)
                || player.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK).getAmplifier() != LOCK_AMPLIFIER) {
            cancel(player);
            return;
        }

        int t = ++state.tick;
        if (t == CAST_TICK) {
            player.swing(InteractionHand.MAIN_HAND, true);
            if (state.efm) AquaFinishEfmBridge.playCast(player, 0);
            player.serverLevel().playSound(null, player.blockPosition(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75F, 1.55F);
            player.serverLevel().sendParticles(ParticleTypes.ENCHANT,
                    player.getX(), player.getY() + 0.75D, player.getZ(),
                    34, 0.75D, 0.5D, 0.75D, 0.04D);
        }

        if (t >= CAST_TICK && t <= LAST_ORB_TICK) drawOrbs(player, t);

        if (t == RELEASE_ANIMATION_TICK) {
            player.swing(InteractionHand.MAIN_HAND, true);
            if (state.efm) AquaFinishEfmBridge.playCast(player, 1);
        }

        if (t == IMPACT_TICK) impact(player, state);

        if (t >= END_TICK) finish(player);
    }

    /** Six independent, visibly glowing particle clusters orbit and ascend. */
    private static void drawOrbs(ServerPlayer player, int tick) {
        ServerLevel level = player.serverLevel();
        double progress = Math.min(tick, IMPACT_TICK) / (double) IMPACT_TICK;
        double radius = 1.20D + progress * 0.55D
                + Math.max(0, tick - IMPACT_TICK) * 0.07D;
        double height = 0.52D + progress * 2.25D
                + Math.max(0, tick - IMPACT_TICK) * 0.055D;

        for (int orb = 0; orb < ORB_COUNT; orb++) {
            double angle = orb * (Math.PI * 2.0D / ORB_COUNT) + tick * 0.075D;
            double x = player.getX() + Math.cos(angle) * radius;
            double y = player.getY() + height + Math.sin(tick * 0.16D + orb) * 0.08D;
            double z = player.getZ() + Math.sin(angle) * radius;

            level.sendParticles(orb % 2 == 0 ? BLUE : PALE, x, y, z,
                    9, 0.11D, 0.11D, 0.11D, 0.0D);
            level.sendParticles(ParticleTypes.END_ROD, x, y, z,
                    2, 0.10D, 0.10D, 0.10D, 0.012D);
        }
    }

    /** Exactly one scripted damage window, regardless of EFM animation colliders. */
    private static void impact(ServerPlayer player, State state) {
        int connected = 0;
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(
                LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
                e -> canHit(player, e, RADIUS))) {
            target.invulnerableTime = 0;
            boolean damaged = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(player.damageSources().indirectMagic(player, player),
                            state.damage * DAMAGE_MULTIPLIER));
            if (!damaged) continue;
            connected++;
            Vec3 motion = target.getDeltaMovement();
            target.setDeltaMovement(motion.x * 0.5D,
                    Math.max(0.95D, motion.y), motion.z * 0.5D);
            target.hurtMarked = true;
        }

        ServerLevel level = player.serverLevel();
        // Visible vertical burst and expanding circular magical shockwave.
        level.sendParticles(ParticleTypes.ENCHANT,
                player.getX(), player.getY() + 1.4D, player.getZ(),
                90, 2.1D, 1.0D, 2.1D, 0.17D);
        level.sendParticles(ParticleTypes.END_ROD,
                player.getX(), player.getY() + 1.4D, player.getZ(),
                34, 1.45D, 0.75D, 1.45D, 0.06D);
        for (int i = 0; i < 36; i++) {
            double angle = Math.PI * 2.0D * i / 36.0D;
            double x = player.getX() + Math.cos(angle) * 3.8D;
            double z = player.getZ() + Math.sin(angle) * 3.8D;
            level.sendParticles(BLUE, x, player.getY() + 0.35D, z,
                    2, 0.15D, 0.16D, 0.15D, 0.0D);
        }
        level.playSound(null, player.blockPosition(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 0.82F);
        if (DEBUG) player.sendSystemMessage(Component.literal(
                "[Aqua Finish] Magic burst: " + connected + " hit(s)"));
    }

    private static boolean canHit(ServerPlayer player, LivingEntity target, double radius) {
        if (target == null || target == player || !target.isAlive() || target.isRemoved()
                || target.level() != player.level()
                || target.distanceToSqr(player) > radius * radius
                || !player.hasLineOfSight(target)) return false;
        if (target instanceof Player other && other.isSpectator()) return false;
        if (player.getServer() == null) return false;
        WorldData world = WorldData.get(player.getServer());
        Party party = world == null ? null : world.getPartyFromMember(player.getUUID());
        return party == null || party.getMember(target.getUUID()) == null || party.getFriendlyFire();
    }

    public static boolean isActive(Player player) {
        return player != null && ACTIVE.containsKey(player.getUUID());
    }

    private static void finish(ServerPlayer player) {
        State state = ACTIVE.remove(player.getUUID());
        if (state == null) return;
        releaseLock(player);
        if (state.efm) TAILS.put(player.getUUID(), new Tail(
                player.level().dimension(),
                player.serverLevel().getGameTime() + EFM_RECOVERY_TICKS));
    }

    private static void cancel(ServerPlayer player) {
        ACTIVE.remove(player.getUUID());
        TAILS.remove(player.getUUID());
        releaseLock(player);
    }

    private static void releaseLock(ServerPlayer player) {
        MobEffectInstance lock = player.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (lock != null && lock.getAmplifier() == LOCK_AMPLIFIER) {
            player.removeEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        }
    }

    /** Ignore normal/EFM melee collider damage while Aqua owns the finisher. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void suppressExtraEfmHits(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()
                || ScriptedAttackDamageHandler.isApplyingDamage()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        if (event.getSource().getDirectEntity() != null
                && event.getSource().getDirectEntity() != attacker) return;

        State state = ACTIVE.get(attacker.getUUID());
        if (state != null && state.efm && state.dimension == attacker.level().dimension()) {
            event.setCanceled(true);
            return;
        }
        Tail tail = TAILS.get(attacker.getUUID());
        if (tail != null && tail.dimension() == attacker.level().dimension()
                && attacker.serverLevel().getGameTime() < tail.expiry()
                && AquaFinishEfmBridge.isEpicFightCombatMode(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ACTIVE.remove(id);
        TAILS.remove(id);
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) cancel(player);
    }
}
