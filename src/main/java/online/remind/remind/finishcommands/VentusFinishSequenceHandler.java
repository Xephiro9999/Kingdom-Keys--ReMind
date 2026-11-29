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
import online.kingdomkeys.kingdomkeys.data.WorldData;
import online.kingdomkeys.kingdomkeys.lib.Party;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.handler.ScriptedAttackDamageHandler;
import online.remind.remind.integration.VentusFinishEfmBridge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class VentusFinishSequenceHandler {
    private VentusFinishSequenceHandler() {}


    private static final int LOCK_AMPLIFIER = 2;
    private static final int LOCK_TICKS = 60;
    private static final int[] ANIMATION_TICKS = {1, 9, 17, 25};
    private static final int[] HIT_TICKS = {5, 13, 21, 29};
    private static final float[] HIT_DAMAGE = {0.38F, 0.38F, 0.38F, 0.75F};
    private static final int END_TICK = 47;
    private static final long EFM_RECOVERY_TICKS = 14L;
    private static final boolean DEBUG = false; // change to false if not testing/debugging

    private static final Map<UUID, State> ACTIVE = new HashMap<>();
    private static final Map<UUID, Tail> TAILS = new HashMap<>();

    private static final class State {
        final ResourceKey<Level> dimension;
        final List<UUID> targets;
        final float baseDamage;
        final boolean efm;
        int tick;

        State(ServerPlayer player, LivingEntity selected, float damage) {
            this.dimension = player.level().dimension();
            this.targets = initialTargets(player, selected);
            this.baseDamage = Math.max(1.0F, damage);
            this.efm = VentusFinishEfmBridge.isEpicFightCombatMode(player);
        }
    }

    private record Tail(ResourceKey<Level> dimension, long expiry) {}

    public static boolean start(ServerPlayer player, LivingEntity selectedTarget, float damage) {
        if (player == null || player.getServer() == null || !player.isAlive()
                || player.isRemoved() || player.isSpectator()
                || ACTIVE.containsKey(player.getUUID())
                || player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)) return false;

        State state = new State(player, selectedTarget, damage);
        TAILS.remove(player.getUUID());
        ACTIVE.put(player.getUUID(), state);
        player.addEffect(new MobEffectInstance(
                ModMobEffectsRM.RM_ANIMATION_LOCK,
                LOCK_TICKS, LOCK_AMPLIFIER, false, false, false));
        if (DEBUG) player.sendSystemMessage(Component.literal(
                "[Ventus Finish] Started, EFM=" + state.efm
                        + ", locked targets=" + state.targets.size()));
        return true;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        Tail tail = TAILS.get(player.getUUID());
        if (tail != null && (tail.dimension() != player.level().dimension()
                || player.serverLevel().getGameTime() >= tail.expiry()
                || !VentusFinishEfmBridge.isEpicFightCombatMode(player))) {
            TAILS.remove(player.getUUID());
        }

        State state = ACTIVE.get(player.getUUID());
        if (state == null) return;
        if (!player.isAlive() || player.isRemoved()
                || state.dimension != player.level().dimension()
                || !player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)) {
            cancel(player);
            return;
        }

        int t = ++state.tick;
        for (int i = 0; i < 4; i++) {
            if (t == ANIMATION_TICKS[i]) {
                player.swing(InteractionHand.MAIN_HAND, true);
                if (state.efm) VentusFinishEfmBridge.playHit(player, i);
            }
            if (t == HIT_TICKS[i]) {
                doHit(player, state, i);
            }
        }

        if (t >= END_TICK) finish(player);
    }

    private static void doHit(ServerPlayer player, State state, int index) {
        int connected = 0;
        for (UUID uuid : state.targets) {
            var entity = player.serverLevel().getEntity(uuid);
            if (!(entity instanceof LivingEntity target) || !canHit(player, target, 8.0D)) continue;
            // Vanilla's hurt cooldown must not collapse our four hits into one.
            target.invulnerableTime = 0;
            float amount = state.baseDamage * HIT_DAMAGE[index];
            boolean hit = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(player.damageSources().playerAttack(player), amount));
            if (!hit) continue;
            connected++;
            if (index == 3) {
                Vec3 away = horizontal(target.position().subtract(player.position()));
                if (away.lengthSqr() < 0.01D) away = horizontal(player.getLookAngle());
                target.push(away.x * 0.65D, 0.24D, away.z * 0.65D);
                target.hurtMarked = true;
            }
        }

        Vec3 forward = horizontal(player.getLookAngle());
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        Vec3 center = player.position().add(forward.scale(1.45D))
                .add(right.scale(index % 2 == 0 ? -0.45D : 0.45D));
        player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK,
                center.x, center.y + 1.0D, center.z,
                2, 0.27D, 0.20D, 0.27D, 0.0D);
        player.serverLevel().sendParticles(ParticleTypes.CRIT,
                center.x, center.y + 1.0D, center.z,
                index == 3 ? 28 : 12, 0.55D, 0.36D, 0.55D, 0.055D);
        player.serverLevel().playSound(null, player.blockPosition(),
                index == 3 ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.0F, 1.1F + index * 0.07F);
        if (DEBUG) player.sendSystemMessage(Component.literal(
                "[Ventus Finish] Hit " + (index + 1) + ": " + connected
                        + "/" + state.targets.size() + " connected"));
    }

    private static List<UUID> initialTargets(ServerPlayer player, LivingEntity selected) {
        List<LivingEntity> targets = new ArrayList<>();
        if (canHit(player, selected, 5.0D)) targets.add(selected);
        Vec3 forward = horizontal(player.getLookAngle());
        List<LivingEntity> nearby = player.serverLevel().getEntitiesOfClass(
                LivingEntity.class, player.getBoundingBox().inflate(4.5D),
                target -> canHit(player, target, 4.5D)
                        && forward.dot(horizontal(target.position()
                                .subtract(player.position()))) >= -0.3D);
        nearby.sort(Comparator.comparingDouble(player::distanceToSqr));
        for (LivingEntity target : nearby) if (!targets.contains(target)) targets.add(target);
        return targets.stream().map(LivingEntity::getUUID).toList();
    }

    private static boolean canHit(ServerPlayer player, LivingEntity target, double radius) {
        if (target == null || target == player || !target.isAlive() || target.isRemoved()
                || target.level() != player.level()
                || target.distanceToSqr(player) > radius * radius
                || !player.hasLineOfSight(target)) return false;
        if (target instanceof Player other && other.isSpectator()) return false;
        if (player.getServer() == null) return false;
        WorldData data = WorldData.get(player.getServer());
        Party party = data == null ? null : data.getPartyFromMember(player.getUUID());
        return party == null || party.getMember(target.getUUID()) == null || party.getFriendlyFire();
    }

    private static Vec3 horizontal(Vec3 v) {
        Vec3 flat = new Vec3(v.x, 0.0D, v.z);
        return flat.lengthSqr() < 1.0E-6D ? new Vec3(0, 0, 1) : flat.normalize();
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
        MobEffectInstance effect = player.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (effect != null && effect.getAmplifier() == LOCK_AMPLIFIER) {
            player.removeEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        }
    }

    /** Block EFM's native attack colliders, but not our four scripted hits. */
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
                && VentusFinishEfmBridge.isEpicFightCombatMode(attacker)) {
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
