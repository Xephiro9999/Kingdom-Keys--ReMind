package online.remind.remind.finishcommands;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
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
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.data.WorldData;
import online.kingdomkeys.kingdomkeys.entity.drops.MunnyEntity;
import online.kingdomkeys.kingdomkeys.lib.Party;
import online.kingdomkeys.kingdomkeys.lib.SoAState;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.handler.ScriptedAttackDamageHandler;
import online.remind.remind.integration.HeatGoldFinishEfmBridge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Heat Slash 1 and Gold Rush. Scripted hits own all damage, while the stock
 * Epic Fight clips are purely visual. No stun, confuse, or burn debuffs.
 * Dedicated RM_ANIMATION_LOCK amplifiers: Heat Slash=7, Gold Rush=8.
 */
@EventBusSubscriber(modid = KingdomKeysReMind.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class HeatGoldFinishSequenceHandler {
    private HeatGoldFinishSequenceHandler() {}

    // Temporary diagnostics; switch to false after both finishes pass testing.
    private static final boolean DEBUG = false;
    // Optional troubleshooting only. Keep false for normal 75% drop behavior.
    private static final boolean FORCE_GOLD_DROP_FOR_TEST = false;
    private static final String VERSION = "V3";
    private static final long EFM_TAIL_TICKS = 14L;
    private enum Kind {
        HEAT_SLASH(7, 50, 35), GOLD_RUSH(8, 60, 37);
        final int amplifier, lockTicks, endTick;
        Kind(int amplifier, int lockTicks, int endTick) {
            this.amplifier = amplifier;
            this.lockTicks = lockTicks;
            this.endTick = endTick;
        }
    }

    private static final class State {
        final Kind kind;
        final ResourceKey<Level> dimension;
        final float damage;
        final boolean efm;
        final boolean ventus;
        final List<UUID> targets;
        final Vec3 startingDirection;
        int tick;

        State(ServerPlayer player, LivingEntity selected, float damage, Kind kind, boolean ventus) {
            this.kind = kind;
            this.dimension = player.level().dimension();
            this.damage = Math.max(1.0F, damage);
            this.efm = HeatGoldFinishEfmBridge.isEpicFightCombatMode(player);
            this.ventus = ventus;
            this.targets = findInitialTargets(player, selected, kind);
            this.startingDirection = horizontal(player.getLookAngle());
        }
    }

    /**
     * Each Gold Rush prize is ONE small Kingdom Keys munny pickup. Kingdom Keys
     * normally merges neighboring drops into one larger-valued orb; prevent
     * merging for this finisher so 1-7 distinct prizes remain visible/pickable.
     * The underlying entity TYPE_MUNNY is unchanged, so clients still render
     * these using the normal Kingdom Keys munny entity renderer.
     */
    private static final class GoldRushSmallMunny extends MunnyEntity {
        GoldRushSmallMunny(Level level, double x, double y, double z) {
            super(level, x, y, z, 1);
        }

        @Override
        protected boolean merges() {
            return false;
        }
    }

    private record Tail(ResourceKey<Level> dimension, long expiresAt) {}
    private static final Map<UUID, State> ACTIVE = new HashMap<>();
    private static final Map<UUID, Tail> TAILS = new HashMap<>();

    public static boolean startHeatSlash(ServerPlayer player, PlayerData kk,
                                         LivingEntity target, float damage) {
        return start(player, target, damage, Kind.HEAT_SLASH,
                kk != null && kk.getChosen() == SoAState.WARRIOR);
    }

    public static boolean startGoldRush(ServerPlayer player, LivingEntity target, float damage) {
        return start(player, target, damage, Kind.GOLD_RUSH, false);
    }

    private static boolean start(ServerPlayer player, LivingEntity selected, float damage,
                                 Kind kind, boolean ventus) {
        if (player == null || player.getServer() == null || !player.isAlive()
                || player.isRemoved() || player.isSpectator()
                || ACTIVE.containsKey(player.getUUID())
                || player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)) {
            if (DEBUG && player != null) debug(player,
                    "START BLOCKED for " + kind + " (dead/spectator/animation lock/active)");
            return false;
        }

        State state = new State(player, selected, damage, kind, ventus);
        ACTIVE.put(player.getUUID(), state);
        TAILS.remove(player.getUUID());
        player.addEffect(new MobEffectInstance(ModMobEffectsRM.RM_ANIMATION_LOCK,
                kind.lockTicks, kind.amplifier, false, false, false));
        if (DEBUG) debug(player, VERSION + " " + kind + " STARTED; EFM=" + state.efm
                + "; lockedTargets=" + state.targets.size());
        return true;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        UUID id = player.getUUID();
        Tail tail = TAILS.get(id);
        if (tail != null && (tail.dimension() != player.level().dimension()
                || player.serverLevel().getGameTime() >= tail.expiresAt())) {
            TAILS.remove(id);
        }
        State state = ACTIVE.get(id);
        if (state == null) return;
        MobEffectInstance lock = player.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (!player.isAlive() || player.isRemoved()
                || player.level().dimension() != state.dimension
                || lock == null || lock.getAmplifier() != state.kind.amplifier) {
            cancel(player);
            return;
        }

        int t = ++state.tick;
        if (state.kind == Kind.HEAT_SLASH) tickHeat(player, state, t);
        else tickGold(player, state, t);
        if (t >= state.kind.endTick) finish(player);
    }

    private static void tickHeat(ServerPlayer player, State state, int t) {
        // Two separate flame-sweep motions. Only Ventus hits during the first.
        if (t == 1 || t == 14) {
            player.swing(InteractionHand.MAIN_HAND, true);
            if (state.efm) HeatGoldFinishEfmBridge.playHeatSlash(player, t == 1 ? 0 : 1);
            else if (DEBUG) debug(player, "HEAT phase " + (t == 1 ? 1 : 2)
                    + ": EFM=false (vanilla combat mode or EFM not detected)");
            player.serverLevel().playSound(null, player.blockPosition(),
                    SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.85F, t == 1 ? 1.18F : 0.94F);
        }

        if (t <= 26) {
            double sweep = t * 0.44D;
            for (int i = 0; i < 16; i++) {
                double angle = sweep + i * (2 * Math.PI / 16);
                double radius = 1.45D + ((t >= 14) ? 0.28D : 0.0D);
                double x = player.getX() + Math.cos(angle) * radius;
                double z = player.getZ() + Math.sin(angle) * radius;
                double y = player.getY() + 0.65D + (i % 3) * 0.22D;
                player.serverLevel().sendParticles(ParticleTypes.FLAME,
                        x, y, z, 1, 0.03D, 0.07D, 0.03D, 0.004D);
            }
        }
        if (t == 7 && state.ventus) heatHit(player, state, 0);
        if (t == 21) heatHit(player, state, 1);
    }

    private static void heatHit(ServerPlayer player, State state, int phase) {
        // The original design makes the opening sweep visual-only for Terra/Aqua.
        float amount = state.damage * (state.ventus ? 0.85F : 1.60F);
        int hits = 0;
        for (LivingEntity target : lookupTargets(player, state.targets, 6.5D)) {
            target.invulnerableTime = 0;
            // Actual Kingdom Keys fire-element damage (not a Burn status effect).
            boolean connected = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(KKDamageTypes.getElementalDamage(KKDamageTypes.FIRE,
                            player, player), amount));
            if (!connected) continue;
            hits++;
            if (phase == 1) pushAway(player, target, 0.40D, 0.16D);
        }
        player.serverLevel().sendParticles(ParticleTypes.FLAME,
                player.getX(), player.getY() + 1.1D, player.getZ(),
                phase == 0 ? 28 : 50, 1.65D, 0.48D, 1.65D, 0.10D);
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F,
                phase == 0 ? 1.25F : 0.92F);
        if (DEBUG) debug(player, "Heat Slash phase " + (phase + 1) + " hits=" + hits);
    }

    private static void tickGold(ServerPlayer player, State state, int t) {
        if (t == 1) {
            Vec3 direction = state.startingDirection;
            player.setDeltaMovement(direction.x * 0.23D, 0.51D, direction.z * 0.23D);
            player.hurtMarked = true;
            player.resetFallDistance();
            player.serverLevel().playSound(null, player.blockPosition(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.20F);
        }
        if (t == 4) {
            player.swing(InteractionHand.MAIN_HAND, true);
            if (state.efm) HeatGoldFinishEfmBridge.playGoldRush(player);
            else if (DEBUG) debug(player,
                    "GOLD: EFM=false (vanilla combat mode or EFM not detected)");
        }
        if (t == 13) goldHit(player, state);
        if (t < state.kind.endTick && !player.onGround()) player.resetFallDistance();
    }

    private static void goldHit(ServerPlayer player, State state) {
        // Retain the initial lock-on target and collect nearby forward-facing enemies.
        Set<UUID> ids = new LinkedHashSet<>(state.targets);
        for (LivingEntity target : findNearby(player, 5.2D)) {
            Vec3 toTarget = horizontal(target.position().subtract(player.position()));
            if (state.startingDirection.dot(toTarget) >= -0.35D) ids.add(target.getUUID());
        }
        // Targets were checked for line of sight when locked or discovered.
        // EFM/root-motion and jumping can break sight briefly at the impact frame.
        List<LivingEntity> candidates = lookupTargets(player, List.copyOf(ids), 9.5D, false);
        int connectedCount = 0, passedRollCount = 0, spawnedCount = 0;
        for (LivingEntity target : candidates) {
            target.invulnerableTime = 0;
            boolean connected = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(player.damageSources().playerAttack(player), state.damage * 1.65F));
            if (!connected) continue;
            connectedCount++;
            pushAway(player, target, 0.62D, 0.22D);
            if (FORCE_GOLD_DROP_FOR_TEST || player.getRandom().nextFloat() < 0.75F) {
                passedRollCount++;
                // Gold Rush's prize count is 1-7 INDIVIDUAL small munny orbs,
                // not a single munny orb with a value of 1-7.
                int prizeCount = 1 + player.getRandom().nextInt(7);
                double startAngle = player.getRandom().nextDouble() * Math.PI * 2.0D;
                for (int i = 0; i < prizeCount; i++) {
                    double angle = startAngle + i * (Math.PI * 2.0D / prizeCount);
                    double spread = 0.28D;
                    GoldRushSmallMunny pickup = new GoldRushSmallMunny(
                            player.level(),
                            target.getX() + Math.cos(angle) * spread,
                            target.getY() + 0.45D,
                            target.getZ() + Math.sin(angle) * spread);
                    if (player.serverLevel().addFreshEntity(pickup)) {
                        spawnedCount++;
                    }
                }
                player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        target.getX(), target.getY() + 1.0D, target.getZ(),
                        12, 0.4D, 0.5D, 0.4D, 0.05D);
            }
        }
        Vec3 center = player.position().add(state.startingDirection.scale(1.15D));
        player.serverLevel().sendParticles(ParticleTypes.CRIT,
                center.x, center.y + 1.0D, center.z,
                35, 0.85D, 0.5D, 0.85D, 0.09D);
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0F, 0.9F);
        if (DEBUG) debug(player, "GOLD impact: candidates=" + candidates.size()
                + ", hitAccepted=" + connectedCount + ", rollsPassed=" + passedRollCount
                + ", individualPrizesSpawned=" + spawnedCount + "; initialTargets=" + state.targets.size());
    }

    private static List<UUID> findInitialTargets(ServerPlayer player,
                                                  LivingEntity selected, Kind kind) {
        double radius = kind == Kind.HEAT_SLASH ? 4.0D : 5.2D;
        List<LivingEntity> found = findNearby(player, radius);
        if (canHit(player, selected, kind == Kind.HEAT_SLASH ? 6.5D : 8.0D)
                && !found.contains(selected)) found.add(selected);
        found.sort(Comparator.comparingDouble(player::distanceToSqr));
        return found.stream().map(LivingEntity::getUUID).toList();
    }

    private static List<LivingEntity> findNearby(ServerPlayer player, double radius) {
        return new ArrayList<>(player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                target -> canHit(player, target, radius)));
    }

    private static List<LivingEntity> lookupTargets(ServerPlayer player, List<UUID> ids, double radius) {
        return lookupTargets(player, ids, radius, true);
    }

    private static List<LivingEntity> lookupTargets(ServerPlayer player, List<UUID> ids,
                                                    double radius, boolean requireSight) {
        List<LivingEntity> result = new ArrayList<>();
        for (UUID id : ids) {
            var entity = player.serverLevel().getEntity(id);
            if (entity instanceof LivingEntity living && canHit(player, living, radius, requireSight))
                result.add(living);
        }
        return result;
    }

    private static boolean canHit(ServerPlayer player, LivingEntity target, double radius) {
        return canHit(player, target, radius, true);
    }

    private static boolean canHit(ServerPlayer player, LivingEntity target,
                                  double radius, boolean requireSight) {
        if (target == null || target == player || !target.isAlive() || target.isRemoved()
                || target.level() != player.level()
                || target.distanceToSqr(player) > radius * radius
                || (requireSight && !player.hasLineOfSight(target))) return false;
        if (target instanceof Player other && other.isSpectator()) return false;
        WorldData world = WorldData.get(player.getServer());
        Party party = world == null ? null : world.getPartyFromMember(player.getUUID());
        return party == null || party.getMember(target.getUUID()) == null || party.getFriendlyFire();
    }

    private static Vec3 horizontal(Vec3 vector) {
        Vec3 flat = new Vec3(vector.x, 0.0D, vector.z);
        return flat.lengthSqr() < 1.0E-6D ? new Vec3(0, 0, 1) : flat.normalize();
    }

    private static void pushAway(ServerPlayer player, LivingEntity target,
                                 double horizontalStrength, double verticalStrength) {
        Vec3 displacement = horizontal(target.position().subtract(player.position()));
        target.push(displacement.x * horizontalStrength,
                verticalStrength, displacement.z * horizontalStrength);
        target.hurtMarked = true;
    }

    private static void debug(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal("[Heat/Gold Finish] " + message));
    }

    private static void finish(ServerPlayer player) {
        State state = ACTIVE.remove(player.getUUID());
        if (state == null) return;
        releaseLock(player, state.kind.amplifier);
        if (state.efm) TAILS.put(player.getUUID(), new Tail(
                player.level().dimension(), player.serverLevel().getGameTime() + EFM_TAIL_TICKS));
    }

    private static void cancel(ServerPlayer player) {
        State state = ACTIVE.remove(player.getUUID());
        TAILS.remove(player.getUUID());
        if (state != null) releaseLock(player, state.kind.amplifier);
    }

    private static void releaseLock(ServerPlayer player, int amplifier) {
        MobEffectInstance lock = player.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (lock != null && lock.getAmplifier() == amplifier)
            player.removeEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        player.resetFallDistance();
    }

    /** Prevent stock EFM collider damage from stacking with scripted hits. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void suppressNativeMelee(LivingIncomingDamageEvent event) {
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
                && attacker.serverLevel().getGameTime() < tail.expiresAt()
                && HeatGoldFinishEfmBridge.isEpicFightCombatMode(attacker)) event.setCanceled(true);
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
