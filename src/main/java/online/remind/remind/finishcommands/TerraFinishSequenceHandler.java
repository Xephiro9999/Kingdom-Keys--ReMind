package online.remind.remind.finishcommands;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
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
import online.remind.remind.integration.TerraFinishEfmBridge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;


@EventBusSubscriber(modid = KingdomKeysReMind.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class TerraFinishSequenceHandler {
    private TerraFinishSequenceHandler() {}

    // Keep these aligned with TerraFinishVanillaRender.java.
    public static final int VISUAL_LOCK_TICKS = 80;
    public static final int FIRST_SPIN_BEGIN = 5;
    public static final int FIRST_SPIN_END = 13;
    public static final int SECOND_SPIN_BEGIN = 15;
    public static final int SECOND_SPIN_END = 23;

    private static final int FIRST_HIT_TICK = 9;
    private static final int SECOND_HIT_TICK = 19;
    private static final int JUMP_TICK = 27;
    private static final int THIRD_HIT_TICK = 33;
    private static final int DIVE_TICK = 37;
    private static final int LANDING_EARLIEST = 39;
    private static final int FALLBACK_FINISH_TICK = 56;
    private static final int HARD_TIMEOUT_TICK = 68;
    private static final int RECOVERY_TICKS = 7;

    // Starting balance values, in order: spin, spin, aerial, overhead.
    private static final float[] DAMAGE_MULTIPLIERS = {0.35F, 0.35F, 0.45F, 1.00F};

    // Toggle for tests: prints successful hits to the caster's chat.
    // Turn off once the dummy consistently reports 4/4.
    private static final boolean DEBUG_HITS = false;
    // Enable temporarily if EFM is still applying extra hits after this fix.
    private static final boolean DEBUG_EFM_BLOCKS = false;
    private static final boolean DEBUG_EFM_ANIMATIONS = false; // Set false after testing

    private static final Map<UUID, State> ACTIVE = new HashMap<>();

    // Only EFM combat mode gets this guard. Not EFM installed/vanilla mode.
    // The short tail catches lingering EFM collider frames after recovery.
    private static final long EFM_TAIL_TICKS = 12L;
    private static final Map<UUID, EfmTail> EFM_DAMAGE_TAIL = new HashMap<>();

    private static final class EfmTail {
        final ResourceKey<Level> dimension;
        final long expiresAt;

        EfmTail(ResourceKey<Level> dimension, long expiresAt) {
            this.dimension = dimension;
            this.expiresAt = expiresAt;
        }
    }

    private enum Phase { GROUND, JUMP, DIVE, RECOVERY }

    private static final class State {
        final ResourceKey<Level> dimension;
        final UUID targetId;
        final Vec3 forward;
        final float damage;
        final boolean efmCombatMode;
        Phase phase = Phase.GROUND;
        int tick;
        int recoveryEnds;
        boolean wasAirborne;

        State(ServerPlayer player, LivingEntity target, float damage) {
            this.dimension = player.level().dimension();
            this.targetId = target == null ? null : target.getUUID();
            this.forward = horizontal(player.getLookAngle(), new Vec3(0, 0, 1));
            this.damage = Math.max(1.0F, damage);
            this.efmCombatMode = TerraFinishEfmBridge.isEpicFightCombatMode(player);
        }
    }

    public static boolean start(ServerPlayer player, LivingEntity selectedTarget, float baseDamage) {
        if (player == null || player.getServer() == null || !player.isAlive()
                || player.isSpectator() || !player.onGround()
                || ACTIVE.containsKey(player.getUUID())
                || player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)) return false;

        LivingEntity target = canHit(player, selectedTarget, 7.0D)
                ? selectedTarget : nearestForwardTarget(player, 7.0D);

        // A second finisher must not inherit the previous finisher's recovery guard.
        EFM_DAMAGE_TAIL.remove(player.getUUID());
        ACTIVE.put(player.getUUID(), new State(player, target, baseDamage));

        if (DEBUG_EFM_ANIMATIONS && KingdomKeysReMind.efmLoaded) {
            player.sendSystemMessage(Component.literal(
                    "[Terra EFM] Sequence started; combat mode="
                            + TerraFinishEfmBridge.isEpicFightCombatMode(player)));
        }

        // Amplifier 1 marks THIS finisher for the client-side vanilla renderer.
        // Other Re:Mind animation locks normally use amplifier 0.
        player.addEffect(new MobEffectInstance(
                ModMobEffectsRM.RM_ANIMATION_LOCK,
                VISUAL_LOCK_TICKS, 1, false, false, false));
        player.resetFallDistance();
        return true;
    }

    public static boolean isActive(Player player) {
        return player != null && ACTIVE.containsKey(player.getUUID());
    }

    /** Abort only. Dimension changes, death and interrupted attacks get no EFM tail. */
    public static void cancel(ServerPlayer player) {
        if (player == null) return;
        EFM_DAMAGE_TAIL.remove(player.getUUID());
        if (ACTIVE.remove(player.getUUID()) != null) {
            releaseFinisherLock(player);
        }
    }

    /** Successful finish: clean up immediately, but absorb trailing EFM attack frames. */
    private static void finish(ServerPlayer player) {
        State state = ACTIVE.remove(player.getUUID());
        if (state == null) return;

        releaseFinisherLock(player);
        if (state.efmCombatMode) {
            EFM_DAMAGE_TAIL.put(player.getUUID(), new EfmTail(
                    player.level().dimension(),
                    player.serverLevel().getGameTime() + EFM_TAIL_TICKS));
        }
    }

    private static void releaseFinisherLock(ServerPlayer player) {
        // Terra only obtains this lock if there was no lock when start() ran.
        player.removeEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        player.resetFallDistance();
    }

    private static boolean blockingEfmMelee(ServerPlayer attacker) {
        State state = ACTIVE.get(attacker.getUUID());
        if (state != null && state.efmCombatMode
                && attacker.level().dimension() == state.dimension) return true;

        EfmTail tail = EFM_DAMAGE_TAIL.get(attacker.getUUID());
        if (tail == null) return false;

        if (tail.dimension != attacker.level().dimension()
                || attacker.serverLevel().getGameTime() >= tail.expiresAt
                || !TerraFinishEfmBridge.isEpicFightCombatMode(attacker)) {
            EFM_DAMAGE_TAIL.remove(attacker.getUUID());
            return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Expire the recovery window even if no one is attacking.
        EfmTail tail = EFM_DAMAGE_TAIL.get(player.getUUID());
        if (tail != null && (player.serverLevel().getGameTime() >= tail.expiresAt
                || player.level().dimension() != tail.dimension)) {
            EFM_DAMAGE_TAIL.remove(player.getUUID());
        }

        State state = ACTIVE.get(player.getUUID());
        if (state == null) return;

        if (!player.isAlive() || player.isRemoved()
                || player.level().dimension() != state.dimension
                || !player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)) {
            cancel(player);
            return;
        }

        int t = ++state.tick;

        if (t == 1) {
            player.swing(InteractionHand.MAIN_HAND, true);
            play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.75F);
        }

        // Draw a single sweep following each spin's arc PER TICK. Don't spawn
        // twelve SWEEP_ATTACK particles all at once (the old white blob).
        // Use Epic Fight's stock motions. Damage remains scripted below.
        if (t == FIRST_SPIN_BEGIN) TerraFinishEfmBridge.playSpinOne(player);
        if (t == SECOND_SPIN_BEGIN) TerraFinishEfmBridge.playSpinTwo(player);

        if (between(t, FIRST_SPIN_BEGIN, FIRST_SPIN_END)) {
            drawSpinTrail(player, state, t, FIRST_SPIN_BEGIN, FIRST_SPIN_END);
        } else if (between(t, SECOND_SPIN_BEGIN, SECOND_SPIN_END)) {
            drawSpinTrail(player, state, t, SECOND_SPIN_BEGIN, SECOND_SPIN_END);
        }

        if (t == FIRST_HIT_TICK) hit(player, state, 0, 4.0D);
        if (t == SECOND_HIT_TICK) hit(player, state, 1, 4.0D);

        if (t == JUMP_TICK) {
            TerraFinishEfmBridge.playRise(player);
            state.phase = Phase.JUMP;
            Vec3 dir = towardTarget(player, state);
            setVelocity(player, dir.x * 0.12D, 0.68D, dir.z * 0.12D);
            play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.92F);
        }

        if (state.phase == Phase.JUMP || state.phase == Phase.DIVE) {
            if (!player.onGround()) state.wasAirborne = true;
            player.resetFallDistance();
        }

        if (t == THIRD_HIT_TICK && state.phase == Phase.JUMP) {
            hit(player, state, 2, 5.0D);
        }

        if (t == DIVE_TICK && state.phase == Phase.JUMP) {
            TerraFinishEfmBridge.playFall(player);
            state.phase = Phase.DIVE;
            Vec3 dir = towardTarget(player, state);
            setVelocity(player, dir.x * 0.16D, -0.70D, dir.z * 0.16D);
        }

        if (state.phase == Phase.DIVE) {
            // Keep the dive moving down. Server-side player motion can otherwise
            // be quickly overwritten by normal input/physics.
            if (!player.onGround() && t < FALLBACK_FINISH_TICK) {
                Vec3 dir = towardTarget(player, state);
                setVelocity(player, dir.x * 0.12D,
                        Math.min(-0.45D, player.getDeltaMovement().y),
                        dir.z * 0.12D);
            }

            // Only ONE fourth hit. Prefer the landing moment; never allow
            // a failed onGround check to silently omit the finishing hit.
            if (t >= LANDING_EARLIEST &&
                    ((state.wasAirborne && player.onGround())
                            || t >= FALLBACK_FINISH_TICK)) {
                hit(player, state, 3, 5.0D);
                state.phase = Phase.RECOVERY;
                state.recoveryEnds = t + RECOVERY_TICKS;
            }
        }

        if (state.phase == Phase.RECOVERY && t >= state.recoveryEnds) {
            finish(player);
        } else if (t >= HARD_TIMEOUT_TICK) {
            cancel(player);
        }
    }

    private static boolean between(int t, int start, int end) {
        return t >= start && t <= end;
    }

    private static void hit(ServerPlayer player, State state, int hitIndex, double radius) {
        if (hitIndex == 3) TerraFinishEfmBridge.playImpact(player);
        player.swing(InteractionHand.MAIN_HAND, true);

        // The SAME original target remains eligible for all four hit windows,
        // even if the player jumps or the target moves slightly during the combo.
        List<LivingEntity> targets = new ArrayList<>();
        LivingEntity lockedTarget = locked(player, state);
        if (canHit(player, lockedTarget, 10.0D)) targets.add(lockedTarget);

        for (LivingEntity nearby : player.serverLevel().getEntitiesOfClass(
                LivingEntity.class, player.getBoundingBox().inflate(radius),
                entity -> canHit(player, entity, radius + 1.0D))) {
            if (!targets.contains(nearby)) targets.add(nearby);
        }

        int successful = 0;
        for (LivingEntity target : targets) {
            if (!canHit(player, target, 10.0D)) continue;
            target.invulnerableTime = 0;
            float damage = state.damage * DAMAGE_MULTIPLIERS[hitIndex];
            boolean connected = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(player.damageSources().playerAttack(player), damage));
            if (!connected) continue;
            successful++;

            // Don't fling a target out of the follow-up strikes.
            if (hitIndex == 3) {
                Vec3 away = horizontal(target.position().subtract(player.position()), state.forward);
                target.push(away.x * 0.60D, 0.32D, away.z * 0.60D);
                target.hurtMarked = true;
            }
        }

        if (hitIndex < 2) {
            play(player, SoundEvents.PLAYER_ATTACK_SWEEP, hitIndex == 0 ? 0.94F : 1.12F);
        } else {
            drawOverhead(player, state, hitIndex == 3);
            play(player, hitIndex == 3 ? SoundEvents.PLAYER_ATTACK_STRONG
                    : SoundEvents.PLAYER_ATTACK_CRIT, hitIndex == 3 ? 0.72F : 1.02F);
        }

        if (DEBUG_HITS) {
            player.sendSystemMessage(Component.literal(
                    "[Terra Finish] Hit " + (hitIndex + 1) + ": "
                            + successful + " connected / " + targets.size() + " targets"));
        }
    }

    private static void drawSpinTrail(ServerPlayer player, State state,
                                      int tick, int begin, int end) {
        double progress = (double)(tick - begin) / Math.max(1, end - begin);
        double angle = progress * Math.PI * 2.0D;
        Vec3 right = new Vec3(-state.forward.z, 0.0D, state.forward.x);
        Vec3 offset = state.forward.scale(Math.cos(angle) * 1.45D)
                .add(right.scale(Math.sin(angle) * 1.45D));
        Vec3 p = player.position().add(offset).add(0, 1.12D, 0);
        player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK,
                p.x, p.y, p.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
    }

    private static void drawOverhead(ServerPlayer player, State state, boolean finishing) {
        Vec3 p = player.position().add(towardTarget(player, state).scale(1.45D))
                .add(0, finishing ? 0.9D : 1.5D, 0);
        player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK,
                p.x, p.y, p.z, 1, 0.05D, 0.08D, 0.05D, 0);
        player.serverLevel().sendParticles(ParticleTypes.CRIT,
                p.x, p.y, p.z, finishing ? 12 : 5, 0.35D, 0.35D, 0.35D, 0.03D);
        if (finishing) player.serverLevel().sendParticles(ParticleTypes.POOF,
                p.x, player.getY() + 0.10D, p.z,
                8, 0.45D, 0.1D, 0.45D, 0.025D);
    }

    private static LivingEntity locked(ServerPlayer player, State state) {
        if (state.targetId == null) return null;
        var entity = player.serverLevel().getEntity(state.targetId);
        return entity instanceof LivingEntity living ? living : null;
    }

    private static LivingEntity nearestForwardTarget(ServerPlayer player, double radius) {
        Vec3 forward = horizontal(player.getLookAngle(), new Vec3(0, 0, 1));
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                target -> canHit(player, target, radius)
                        && horizontal(target.position().subtract(player.position()), Vec3.ZERO)
                        .dot(forward) > 0.0D
        ).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    private static boolean canHit(ServerPlayer player, LivingEntity target, double maxDistance) {
        if (target == null || target == player || !target.isAlive() || target.isRemoved()
                || target.level() != player.level()
                || target.distanceToSqr(player) > maxDistance * maxDistance
                || !player.hasLineOfSight(target)) return false;
        if (target instanceof Player other && other.isSpectator()) return false;
        if (player.getServer() == null) return false;
        WorldData world = WorldData.get(player.getServer());
        Party party = world == null ? null : world.getPartyFromMember(player.getUUID());
        return party == null || party.getMember(target.getUUID()) == null || party.getFriendlyFire();
    }

    private static Vec3 towardTarget(ServerPlayer player, State state) {
        LivingEntity target = locked(player, state);
        if (canHit(player, target, 12.0D)) {
            return horizontal(target.position().subtract(player.position()), state.forward);
        }
        return state.forward;
    }

    private static Vec3 horizontal(Vec3 vector, Vec3 fallback) {
        Vec3 flat = new Vec3(vector.x, 0, vector.z);
        return flat.lengthSqr() < 1.0E-6D ? fallback : flat.normalize();
    }

    private static void setVelocity(ServerPlayer player, double x, double y, double z) {
        player.setDeltaMovement(x, y, z);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    private static void play(ServerPlayer player, SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.blockPosition(),
                sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
    
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void suppressNativeEfmFinisherHits(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (ScriptedAttackDamageHandler.isApplyingDamage()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        // EFM melee typically has the player as direct entity. A null direct
        // entity is also accepted for custom EFM melee sources; an actual
        // different entity is a projectile/collider that we must leave alone.
        if (event.getSource().getDirectEntity() != null
                && event.getSource().getDirectEntity() != attacker) return;
        if (blockingEfmMelee(attacker)) {
            event.setCanceled(true);
            if (DEBUG_EFM_BLOCKS) {
                KingdomKeysReMind.LOGGER.info(
                        "[Terra EFM] Blocked extra melee hit from {} (type={}, direct={})",
                        attacker.getName().getString(),
                        event.getSource().getMsgId(),
                        event.getSource().getDirectEntity());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && isActive(player)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ACTIVE.remove(id);
        EFM_DAMAGE_TAIL.remove(id);
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) cancel(player);
    }
}
