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

@EventBusSubscriber(modid = KingdomKeysReMind.MODID)
public final class TerraFinishSequenceHandler {
    private TerraFinishSequenceHandler() {}

    // Keep these aligned with TerraFinishVanillaRender.java.
    public static final int VISUAL_LOCK_TICKS = 80;
    public static final int FIRST_SPIN_BEGIN = BbsFinishCues.tick(11);
    public static final int FIRST_SPIN_END = BbsFinishCues.tick(19);
    public static final int SECOND_SPIN_BEGIN = BbsFinishCues.tick(20);
    public static final int SECOND_SPIN_END = BbsFinishCues.tick(28);
    private static final int[] CONTACTS = {15, 24, 35};
    private static final int[] AIR_CONTACTS = {15, 24};
    private static final int[] SLAM_CONTACT = {35};
    private static final int TAKEOFF = BbsFinishCues.tick(14);
    private static final int DIVE = BbsFinishCues.tick(32);
    private static final float[] DAMAGE_MULTIPLIERS = {.70F, .45F, 1.00F};

    // Toggle for tests: prints successful hits to the caster's chat.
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



    private static final class State {
        final ResourceKey<Level> dimension;
        final UUID targetId;
        final Vec3 forward;
        final float damage;
        final boolean efmCombatMode;

        int tick;
        final TerraLanding landing = new TerraLanding();



        State(ServerPlayer player, LivingEntity target, float damage) {
            this.dimension = player.level().dimension();
            this.targetId = target == null ? null : target.getUUID();
            this.forward = FinishCombat.horizontal(player.getLookAngle(), new Vec3(0, 0, 1));
            this.damage = Math.max(1.0F, damage);
            this.efmCombatMode = TerraFinishEfmBridge.isEpicFightCombatMode(player);
        }
    }

    public static boolean start(ServerPlayer player, LivingEntity selectedTarget, float baseDamage) {
        if (player == null || player.getServer() == null || !player.isAlive()
                || player.isSpectator() || !player.onGround()
                || ACTIVE.containsKey(player.getUUID())
                || player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)) return false;

        LivingEntity target = FinishCombat.canHit(player, selectedTarget, 7.0D)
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

        if (t == 1 && state.efmCombatMode) TerraFinishEfmBridge.playSpinOne(player);
        if (t == TAKEOFF) {
            Vec3 dir = towardTarget(player, state);
            // Centre normal ground contact around the original frame 35.
            setVelocity(player, dir.x * .12, .53, dir.z * .12);
        }
        if (t == DIVE && !player.onGround() && !state.landing.impacted()) {
            Vec3 dir = towardTarget(player, state);
            setVelocity(player, dir.x * .16, Math.min(-.72, player.getDeltaMovement().y), dir.z * .16);
        }
        if (!state.landing.impacted() && t <= BbsFinishCues.tick(35)) player.resetFallDistance();
        if (t <= BbsFinishCues.tick(27)) {
            BbsFinishCues.trail(player, state.forward, BbsFinishCues.TERRA, AIR_CONTACTS, t);
            for (int i = 0; i < AIR_CONTACTS.length; i++) {
                if (t == BbsFinishCues.tick(AIR_CONTACTS[i])) hit(player, state, i, i == 0 ? 4 : 5);
            }
        }
        if (t <= TAKEOFF) return;
        switch (state.landing.update(t, player.onGround())) {
            case IMPACT -> {
                if (state.efmCombatMode) TerraFinishEfmBridge.playImpact(player);
                BbsFinishCues.trail(player, state.forward, BbsFinishCues.TERRA, SLAM_CONTACT, BbsFinishCues.tick(35));
                hit(player, state, 2, 5.0D);
            }
            case WAIT -> {
                if (t >= DIVE && t < BbsFinishCues.tick(35))
                    BbsFinishCues.trail(player, state.forward, BbsFinishCues.TERRA, SLAM_CONTACT, t);
            }
            case FINISH -> finish(player);
            case CANCEL -> cancel(player);
        }
    }

    private static void hit(ServerPlayer player, State state, int hitIndex, double radius) {
        if (!state.efmCombatMode) player.swing(InteractionHand.MAIN_HAND, true);
        List<LivingEntity> targets = new ArrayList<>();
        LivingEntity lockedTarget = locked(player, state);
        if (FinishCombat.canHit(player, lockedTarget, 10.0D)) targets.add(lockedTarget);

        for (LivingEntity nearby : player.serverLevel().getEntitiesOfClass(
                LivingEntity.class, player.getBoundingBox().inflate(radius),
                entity -> FinishCombat.canHit(player, entity, radius + 1.0D))) {
            if (!targets.contains(nearby)) targets.add(nearby);
        }

        int successful = 0;
        for (LivingEntity target : targets) {
            if (!FinishCombat.canHit(player, target, 10.0D)) continue;
            target.invulnerableTime = 0;
            float damage = state.damage * DAMAGE_MULTIPLIERS[hitIndex];
            boolean connected = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(player.damageSources().playerAttack(player), damage));
            if (!connected) continue;
            successful++;

            // Don't fling a target out of the follow-up strikes.
            if (hitIndex == 2) {
                Vec3 away = FinishCombat.horizontal(target.position().subtract(player.position()), state.forward);
                target.push(away.x * 0.60D, 0.32D, away.z * 0.60D);
                target.hurtMarked = true;
            }
        }

        Vec3 tip = BbsFinishCues.tip(player, state.forward, BbsFinishCues.TERRA, CONTACTS[hitIndex]);
        boolean slam = hitIndex == 2;
        player.serverLevel().sendParticles(ParticleTypes.CRIT, tip.x, tip.y, tip.z,
                slam ? 20 : 8, .23, .18, .23, .05);
        if (slam) player.serverLevel().sendParticles(ParticleTypes.POOF, tip.x, tip.y, tip.z,
                12, .5, .1, .5, .025);
        play(player, slam ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP,
                slam ? .72F : .94F + .18F * hitIndex);

        if (DEBUG_HITS) {
            player.sendSystemMessage(Component.literal(
                    "[Terra Finish] Hit " + (hitIndex + 1) + ": "
                            + successful + " connected / " + targets.size() + " targets"));
        }
    }

    private static LivingEntity locked(ServerPlayer player, State state) {
        if (state.targetId == null) return null;
        var entity = player.serverLevel().getEntity(state.targetId);
        return entity instanceof LivingEntity living ? living : null;
    }

    private static LivingEntity nearestForwardTarget(ServerPlayer player, double radius) {
        Vec3 forward = FinishCombat.horizontal(player.getLookAngle(), new Vec3(0, 0, 1));
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                target -> FinishCombat.canHit(player, target, radius)
                        && FinishCombat.horizontal(target.position().subtract(player.position()), Vec3.ZERO)
                        .dot(forward) > 0.0D
        ).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    private static Vec3 towardTarget(ServerPlayer player, State state) {
        LivingEntity target = locked(player, state);
        if (FinishCombat.canHit(player, target, 12.0D)) {
            return FinishCombat.horizontal(target.position().subtract(player.position()), state.forward);
        }
        return state.forward;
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
