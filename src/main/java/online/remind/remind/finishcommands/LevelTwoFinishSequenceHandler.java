package online.remind.remind.finishcommands;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import online.remind.remind.integration.LevelTwoFinishEfmBridge;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Three Level 2 BBS Finish Commands. Only this class applies damage;
 * EFM stock animations are visual, and native EFM hitboxes are suppressed.
 *
 * LOCK AMPLIFIERS: Terra=1, Ventus=2, Aqua=3, Rock=4, Air=5, Pulse=6.
 */
@EventBusSubscriber(modid = KingdomKeysReMind.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class LevelTwoFinishSequenceHandler {
    private LevelTwoFinishSequenceHandler() {}

    private enum Kind {
        RISING_ROCK(4, 88, 73),
        AIR_FLAIR(5, 40, 27),
        MAGIC_PULSE(6, 70, 49);

        final int amplifier;
        final int lockTicks;
        final int endTick;

        Kind(int amplifier, int lockTicks, int endTick) {
            this.amplifier = amplifier;
            this.lockTicks = lockTicks;
            this.endTick = endTick;
        }
    }

    // Change to true temporarily to see each scripted hit and EFM-mode detection.
    private static final boolean DEBUG = false;
    private static final long EFM_TAIL_TICKS = 18L;
    private static final int[] ROCK_ANIM_TICKS = {1, 11, 21, 31, 43};
    private static final int[] ROCK_HIT_TICKS = {6, 16, 26, 36};
    private static final float[] ROCK_HIT_DAMAGE = {0.40F, 0.40F, 0.40F, 0.40F};
    private static final int[] AIR_HIT_TICKS = {4, 9, 14, 19};
    private static final float AIR_HIT_DAMAGE = 0.46F;

    private static final DustParticleOptions PULSE_BLUE = new DustParticleOptions(
            new Vector3f(0.32F, 0.75F, 1.0F), 1.7F);
    private static final DustParticleOptions PULSE_VIOLET = new DustParticleOptions(
            new Vector3f(0.70F, 0.48F, 1.0F), 1.7F);

    private static final Map<UUID, State> ACTIVE = new HashMap<>();
    private static final Map<UUID, Tail> TAILS = new HashMap<>();

    private static final class State {
        final Kind kind;
        final ResourceKey<Level> dimension;
        final List<UUID> targets;
        final float damage;
        final boolean efm;
        int tick;

        State(ServerPlayer player, LivingEntity selectedTarget, float baseDamage, Kind kind) {
            this.kind = kind;
            this.dimension = player.level().dimension();
            this.damage = Math.max(1.0F, baseDamage);
            this.efm = LevelTwoFinishEfmBridge.isEpicFightCombatMode(player);
            this.targets = kind == Kind.MAGIC_PULSE
                    ? List.of() : captureTargets(player, selectedTarget, kind);
        }
    }

    private record Tail(ResourceKey<Level> dimension, long expiry) {}

    public static boolean startRisingRock(ServerPlayer player, LivingEntity target, float damage) {
        return start(player, target, damage, Kind.RISING_ROCK);
    }

    public static boolean startAirFlair(ServerPlayer player, LivingEntity target, float damage) {
        return start(player, target, damage, Kind.AIR_FLAIR);
    }

    public static boolean startMagicPulse(ServerPlayer player, LivingEntity target, float damage) {
        return start(player, target, damage, Kind.MAGIC_PULSE);
    }

    private static boolean start(ServerPlayer player, LivingEntity target, float damage, Kind kind) {
        if (player == null || player.getServer() == null || !player.isAlive()
                || player.isRemoved() || player.isSpectator()
                || ACTIVE.containsKey(player.getUUID())
                || player.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)) return false;

        State state = new State(player, target, damage, kind);
        TAILS.remove(player.getUUID());
        ACTIVE.put(player.getUUID(), state);
        player.addEffect(new MobEffectInstance(ModMobEffectsRM.RM_ANIMATION_LOCK,
                kind.lockTicks, kind.amplifier, false, false, false));

        if (DEBUG) player.sendSystemMessage(Component.literal(
                "[Level 2 Finish] " + kind + " started; EFM=" + state.efm
                        + "; targets=" + state.targets.size()));
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        // Install the EFM motion/speed override on the physical client too.
        // EFM players apply root movement client-side; a server-only override
        // would still let the client slide forward and desync.
        if (event.getEntity().level().isClientSide()) {
            LevelTwoFinishEfmBridge.prepareStationaryAirFlair();
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        Tail tail = TAILS.get(player.getUUID());
        if (tail != null && (tail.dimension() != player.level().dimension()
                || player.serverLevel().getGameTime() >= tail.expiry()
                || !LevelTwoFinishEfmBridge.isEpicFightCombatMode(player))) {
            TAILS.remove(player.getUUID());
        }

        State state = ACTIVE.get(player.getUUID());
        if (state == null) return;

        MobEffectInstance lock = player.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (!player.isAlive() || player.isRemoved()
                || player.level().dimension() != state.dimension
                || lock == null || lock.getAmplifier() != state.kind.amplifier) {
            cancel(player);
            return;
        }

        int tick = ++state.tick;
        switch (state.kind) {
            case RISING_ROCK -> tickRisingRock(player, state, tick);
            case AIR_FLAIR -> tickAirFlair(player, state, tick);
            case MAGIC_PULSE -> tickMagicPulse(player, state, tick);
        }

        if (tick >= state.kind.endTick) finish(player);
    }

    /** Rising Rock 1: four weapon strikes, then ONE shockwave. No RR2 boulders. */
    private static void tickRisingRock(ServerPlayer player, State state, int tick) {
        for (int i = 0; i < ROCK_ANIM_TICKS.length; i++) {
            if (tick == ROCK_ANIM_TICKS[i]) {
                player.swing(InteractionHand.MAIN_HAND, true);
                if (state.efm) LevelTwoFinishEfmBridge.playRisingRock(player, i);
            }
        }

        // A slight hop accents the third and fourth strike, but damage remains scripted.
        if (tick == 23) {
            Vec3 forward = horizontal(player.getLookAngle());
            player.setDeltaMovement(forward.x * 0.13D, 0.31D, forward.z * 0.13D);
            player.hurtMarked = true;
        }

        for (int i = 0; i < ROCK_HIT_TICKS.length; i++) {
            if (tick == ROCK_HIT_TICKS[i]) rockHit(player, state, i);
        }
        if (tick == 49) rockShockwave(player, state);
    }

    private static void rockHit(ServerPlayer player, State state, int index) {
        int connected = 0;
        for (LivingEntity target : targetsById(player, state.targets, 8.0D)) {
            target.invulnerableTime = 0;
            float amount = state.damage * ROCK_HIT_DAMAGE[index];
            boolean hit = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(player.damageSources().playerAttack(player), amount));
            if (!hit) continue;
            connected++;
            if (index == 3) {
                target.push(0.0D, 0.35D, 0.0D);
                target.hurtMarked = true;
            }
        }

        Vec3 forward = horizontal(player.getLookAngle());
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        Vec3 center = player.position().add(forward.scale(1.2D))
                .add(right.scale(index % 2 == 0 ? -0.45D : 0.45D));
        player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK,
                center.x, center.y + 1.05D, center.z,
                2, 0.30D, 0.26D, 0.30D, 0.0D);
        player.serverLevel().sendParticles(ParticleTypes.CRIT,
                center.x, center.y + 1.05D, center.z,
                17, 0.58D, 0.37D, 0.58D, 0.07D);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.91F + index * 0.08F);
        debug(player, "Rising Rock strike " + (index + 1) + ": " + connected);
    }

    private static void rockShockwave(ServerPlayer player, State state) {
        // Original targets remain eligible if the jumping strikes moved them slightly;
        // fresh enemies near the burst are also hit once. UUIDs prevent duplicates.
        Set<UUID> uuids = new LinkedHashSet<>(state.targets);
        for (LivingEntity target : nearby(player, 4.3D)) uuids.add(target.getUUID());
        int connected = 0;
        for (LivingEntity target : targetsById(player, List.copyOf(uuids), 7.5D)) {
            target.invulnerableTime = 0;
            boolean hit = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(player.damageSources().playerAttack(player), state.damage * 0.65F));
            if (!hit) continue;
            connected++;
            pushAway(player, target, 0.55D, 0.28D);
            // 50% Stun approximation: 3.3 seconds of severe Slowness.
            if (player.getRandom().nextFloat() < 0.50F) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 66, 5));
            }
        }
        ring(player.serverLevel(), player.position().add(0, 0.3D, 0), 3.2D,
                ParticleTypes.CRIT, 32);
        player.serverLevel().sendParticles(ParticleTypes.POOF,
                player.getX(), player.getY() + 0.25D, player.getZ(),
                38, 1.45D, 0.22D, 1.45D, 0.06D);
        sound(player, SoundEvents.GENERIC_EXPLODE.value(), 0.72F);
        debug(player, "Rising Rock shockwave: " + connected);
    }

    /** Air Flair 1: one continuous spinning animation and four scripted wind hits. */
    private static void tickAirFlair(ServerPlayer player, State state, int tick) {
        // No dash/launch for the caster. EFM's animation root displacement is
        // separately disabled on client and server in the EFM helper.
        Vec3 velocity = player.getDeltaMovement();
        if (velocity.x != 0.0D || velocity.z != 0.0D) {
            player.setDeltaMovement(0.0D, velocity.y, 0.0D);
            player.hurtMarked = true;
        }
        if (tick == 1) {
            player.swing(InteractionHand.MAIN_HAND, true);
            if (state.efm) LevelTwoFinishEfmBridge.playAirFlair(player);
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.35F);
        }

        for (int i = 0; i < AIR_HIT_TICKS.length; i++) {
            if (tick == AIR_HIT_TICKS[i]) airHit(player, state, i);
        }
    }

    private static void airHit(ServerPlayer player, State state, int index) {
        int connected = 0;
        for (LivingEntity target : targetsById(player, state.targets, 8.0D)) {
            target.invulnerableTime = 0;
            boolean hit = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(player.damageSources().playerAttack(player), state.damage * AIR_HIT_DAMAGE));
            if (!hit) continue;
            connected++;
            target.push(0.0D, index == 3 ? 0.70D : 0.22D, 0.0D);
            target.hurtMarked = true;
            if (index == 3) {
                pushAway(player, target, 0.32D, 0.14D);
                // 25% Stun approximation; no fake claim of actual AI stun.
                if (player.getRandom().nextFloat() < 0.25F) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 66, 5));
                }
            }
        }
        ring(player.serverLevel(), player.position().add(0, 1.05D, 0),
                1.8D + index * 0.25D, ParticleTypes.CLOUD, 24);
        player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK,
                player.getX(), player.getY() + 1.15D, player.getZ(),
                3, 1.2D, 0.35D, 1.2D, 0.01D);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.23F + index * 0.07F);
        debug(player, "Air Flair hit " + (index + 1) + ": " + connected);
    }

    /** Magic Pulse 1: TWO rising magical orbs and ONE scripted AoE hit. */
    private static void tickMagicPulse(ServerPlayer player, State state, int tick) {
        if (tick == 1) {
            player.swing(InteractionHand.MAIN_HAND, true);
            if (state.efm) LevelTwoFinishEfmBridge.playMagicPulse(player, 0);
            sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.25F);
        }
        if (tick == 17 && state.efm) LevelTwoFinishEfmBridge.playMagicPulse(player, 1);
        if (tick <= 36) drawMagicPulse(player, tick);
        if (tick == 24) magicPulseHit(player, state);
    }

    private static void drawMagicPulse(ServerPlayer player, int tick) {
        ServerLevel level = player.serverLevel();
        for (int orb = 0; orb < 2; orb++) {
            double angle = tick * 0.32D + orb * Math.PI;
            double radius = 1.65D;
            double x = player.getX() + Math.cos(angle) * radius;
            double y = player.getY() + 0.45D + tick * 0.12D;
            double z = player.getZ() + Math.sin(angle) * radius;
            level.sendParticles(orb == 0 ? PULSE_BLUE : PULSE_VIOLET,
                    x, y, z, 11, 0.15D, 0.15D, 0.15D, 0.004D);
            level.sendParticles(ParticleTypes.END_ROD,
                    x, y, z, 3, 0.07D, 0.07D, 0.07D, 0.002D);
        }
    }

    private static void magicPulseHit(ServerPlayer player, State state) {
        int connected = 0;
        for (LivingEntity target : nearby(player, 4.2D)) {
            boolean hit = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(player.damageSources().playerAttack(player), state.damage * 1.35F));
            if (!hit) continue;
            connected++;
            target.push(0.0D, 0.92D, 0.0D);
            target.hurtMarked = true;
            // 25% Confuse placeholder: Slowness + Weakness, not AI target swapping.
            if (player.getRandom().nextFloat() < 0.25F) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 66, 1));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 66, 0));
            }
        }
        player.serverLevel().sendParticles(ParticleTypes.ENCHANT,
                player.getX(), player.getY() + 1.2D, player.getZ(),
                65, 2.2D, 0.8D, 2.2D, 0.14D);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.05F);
        debug(player, "Magic Pulse burst: " + connected);
    }

    private static List<UUID> captureTargets(ServerPlayer player, LivingEntity selected, Kind kind) {
        List<LivingEntity> targets = new ArrayList<>();
        double radius = kind == Kind.RISING_ROCK ? 4.4D : 4.5D;
        if (canHit(player, selected, 6.5D)) targets.add(selected);
        Vec3 forward = horizontal(player.getLookAngle());
        List<LivingEntity> found = nearby(player, radius);
        if (kind == Kind.RISING_ROCK) {
            found.removeIf(target -> forward.dot(horizontal(target.position()
                    .subtract(player.position()))) < -0.45D);
        }
        found.sort(Comparator.comparingDouble(player::distanceToSqr));
        for (LivingEntity target : found) if (!targets.contains(target)) targets.add(target);
        return targets.stream().map(LivingEntity::getUUID).toList();
    }

    private static List<LivingEntity> targetsById(ServerPlayer player, List<UUID> ids, double radius) {
        List<LivingEntity> targets = new ArrayList<>();
        for (UUID id : ids) {
            var entity = player.serverLevel().getEntity(id);
            if (entity instanceof LivingEntity target && canHit(player, target, radius)) {
                targets.add(target);
            }
        }
        return targets;
    }

    private static List<LivingEntity> nearby(ServerPlayer player, double radius) {
        return new ArrayList<>(player.serverLevel().getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                target -> canHit(player, target, radius)));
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

    private static Vec3 horizontal(Vec3 v) {
        Vec3 flat = new Vec3(v.x, 0.0D, v.z);
        return flat.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
    }

    private static void pushAway(ServerPlayer player, LivingEntity target,
                                 double horizontalImpulse, double verticalImpulse) {
        Vec3 away = horizontal(target.position().subtract(player.position()));
        target.push(away.x * horizontalImpulse, verticalImpulse, away.z * horizontalImpulse);
        target.hurtMarked = true;
    }

    private static void ring(ServerLevel level, Vec3 center, double radius,
                             net.minecraft.core.particles.ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2.0D / count;
            level.sendParticles(particle,
                    center.x + Math.cos(angle) * radius,
                    center.y, center.z + Math.sin(angle) * radius,
                    2, 0.06D, 0.08D, 0.06D, 0.02D);
        }
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.blockPosition(),
                sound, SoundSource.PLAYERS, 1.0F, pitch);
    }

    private static void debug(ServerPlayer player, String text) {
        if (DEBUG) player.sendSystemMessage(Component.literal("[Level 2 Finish] " + text));
    }

    private static void finish(ServerPlayer player) {
        State state = ACTIVE.remove(player.getUUID());
        if (state == null) return;
        releaseLock(player, state.kind.amplifier);
        if (state.efm) {
            TAILS.put(player.getUUID(), new Tail(player.level().dimension(),
                    player.serverLevel().getGameTime() + EFM_TAIL_TICKS));
        }
    }

    private static void cancel(ServerPlayer player) {
        State state = ACTIVE.remove(player.getUUID());
        TAILS.remove(player.getUUID());
        if (state != null) releaseLock(player, state.kind.amplifier);
    }

    private static void releaseLock(ServerPlayer player, int amplifier) {
        MobEffectInstance effect = player.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (effect != null && effect.getAmplifier() == amplifier) {
            player.removeEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        }
    }

    /** Cancel stock EFM collider hits at the earliest damage event, not our scripted hits. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void suppressExtraEfmDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()
                || ScriptedAttackDamageHandler.isApplyingDamage()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        if (event.getSource().getDirectEntity() != null
                && event.getSource().getDirectEntity() != attacker) return;

        State state = ACTIVE.get(attacker.getUUID());
        if (state != null && state.efm
                && state.dimension == attacker.level().dimension()) {
            event.setCanceled(true);
            return;
        }
        Tail tail = TAILS.get(attacker.getUUID());
        if (tail != null && tail.dimension() == attacker.level().dimension()
                && attacker.serverLevel().getGameTime() < tail.expiry()
                && LevelTwoFinishEfmBridge.isEpicFightCombatMode(attacker)) {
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
