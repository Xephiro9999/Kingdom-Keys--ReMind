package online.remind.remind.handler;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.remind.remind.ability.ModAbilitiesRM;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import online.remind.remind.entity.effects.FlameMirageAfterimageEntity;
import online.kingdomkeys.kingdomkeys.data.WorldData;
import online.kingdomkeys.kingdomkeys.lib.Party;

import java.util.Map;
import java.util.WeakHashMap;

public final class FlameMirageHandler {
    private FlameMirageHandler() {}

    private static final boolean DEBUG = false;
    private static final int DEFENSIVE_THRESHOLD = 3;
    private static final int OFFENSIVE_THRESHOLD = 7;
    private static final int DEFENSIVE_COOLDOWN = 100;
    private static final int OFFENSIVE_COOLDOWN = 40;
    private static final int FIRE_DURATION = 3;
    private static final float DAMAGE_MULTIPLIER = 1.5F;
    private static final double MAX_TELEPORT_DISTANCE = 16.0D;
    private static final Map<ServerPlayer, MirageState> STATES = new WeakHashMap<>();

    private static final class MirageState {
        int incomingHits;
        int outgoingHits;
        long defensiveReadyAt;
        long offensiveReadyAt;
        boolean inferno;
    }

    private static MirageState stateFor(ServerPlayer player, boolean inferno) {
        MirageState state = STATES.computeIfAbsent(player, ignored -> new MirageState());
        if (state.inferno != inferno) {
            state.inferno = inferno;
            state.incomingHits = 0;
            state.outgoingHits = 0;
            // Preserve cooldowns across mode changes.
        }
        return state;
    }

    // Called only by the existing EntityEventsRM.hurtEvent listener.
    public static void debugHook(ServerPlayer player, boolean equipped, LivingDamageEvent.Pre event) {
        debug(player, "Outgoing hook | Equipped: " + equipped
                + " | Source: " + event.getSource().getMsgId()
                + " | Direct: " + (event.getSource().getDirectEntity() == player)
                + " | Damage: " + event.getNewDamage());
    }

    public static void clearState(ServerPlayer player) {
        STATES.remove(player);
    }

    private static boolean validDamage(LivingDamageEvent.Pre event) {
        return event.getNewDamage() > 0 && Float.isFinite(event.getNewDamage());
    }

    public static boolean validTarget(ServerPlayer player, LivingEntity target) {
        return target != player && target.isAlive() && player.isAlive()
                && target.level() == player.level() && !player.isAlliedTo(target)
                && !isPartyMember(player, target)
                && player.distanceToSqr(target) <= MAX_TELEPORT_DISTANCE * MAX_TELEPORT_DISTANCE;
    }

    private static boolean isPartyMember(ServerPlayer player, LivingEntity target) {
        if (player.getServer() == null) return false;
        WorldData worldData = WorldData.get(player.getServer());
        if (worldData == null) return false;
        Party playerParty = worldData.getPartyFromMember(player.getUUID());
        if (playerParty == null) return false;
        Party targetParty = worldData.getPartyFromMember(target.getUUID());
        return targetParty != null && (playerParty == targetParty || playerParty.equals(targetParty));
    }

    public static boolean handleIncoming(ServerPlayer player, LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)
                || !validTarget(player, attacker) || !validDamage(event)) return false;

        boolean inferno = KitsunesRageHandler.isActive(PlayerData.get(player));
        int threshold = inferno ? 2 : DEFENSIVE_THRESHOLD;
        MirageState state = stateFor(player, inferno);
        long now = player.getServer().overworld().getGameTime();
        state.incomingHits = Math.min(threshold, state.incomingHits + 1);
        debug(player, "Incoming: " + state.incomingHits + "/" + threshold);
        if (state.incomingHits < threshold) return false;
        if (now < state.defensiveReadyAt) {
            debug(player, "Defensive cooldown: " + (state.defensiveReadyAt - now) + " ticks");
            return false;
        }
        if (!teleportBehind(player, attacker)) {
            debug(player, "Defensive teleport failed: no safe destination");
            return false;
        }
        state.incomingHits = 0;
        state.defensiveReadyAt = now + (inferno ? 60 : DEFENSIVE_COOLDOWN);
        event.setNewDamage(0.0F);
        attacker.igniteForSeconds(inferno ? 5 : FIRE_DURATION);
        debug(player, inferno ? "DEFENSIVE INFERNO MIRAGE!" : "DEFENSIVE MIRAGE ACTIVATED!");
        playMirageSound(player, inferno, false);
        return true;
    }

    // The existing Pre hook charges the counter only on valid melee damage.
    public static void handleOutgoing(ServerPlayer player, LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (ElementalDamageConversion.isConverting()) return;
        if (!validTarget(player, target) || !validDamage(event)
                || !isMelee(player, event.getSource())) return;

        if (KitsunesRageHandler.isActive(PlayerData.get(player))) return;
        MirageState state = stateFor(player, false);
        state.outgoingHits = Math.min(OFFENSIVE_THRESHOLD - 1, state.outgoingHits + 1);
        debug(player, "Outgoing charge: " + state.outgoingHits + "/" + OFFENSIVE_THRESHOLD);
    }

    private static boolean isMelee(ServerPlayer player, DamageSource source) {
        return source.getEntity() == player && source.getDirectEntity() == player
                && (source.is(DamageTypes.PLAYER_ATTACK) || "offhand".equals(source.getMsgId()));
    }

    // Called at LivingEntity.hurt HEAD, before the damage pipeline runs.
    // null means leave the original attack completely untouched.
    public static Boolean tryConvertOutgoing(LivingEntity target, DamageSource source, float amount) {
        if (ElementalDamageConversion.isConverting()
                || !(source.getEntity() instanceof ServerPlayer player)
                || !isMelee(player, source)
                || !Float.isFinite(amount) || amount <= 0
                || !validTarget(player, target)) return null;

        PlayerData data = PlayerData.get(player);
        if (data == null) return null;
        boolean inferno = KitsunesRageHandler.isActive(data);
        boolean equipped = data.isAbilityEquipped(ModAbilitiesRM.FLAME_MIRAGE);
        if (!equipped) clearState(player);
        if (!inferno && !equipped) return null;

        MirageState state = equipped ? stateFor(player, inferno) : null;
        int threshold = inferno ? 3 : OFFENSIVE_THRESHOLD;
        long now = player.getServer().overworld().getGameTime();
        boolean proc = state != null && state.outgoingHits >= threshold - 1
                && now >= state.offensiveReadyAt && findDestination(player, target) != null;
        if (!inferno && !proc) return null;

        float meleeDamage = ElementalDamageConversion.calculateMeleeDamage(player, source, amount);
        if (!Float.isFinite(meleeDamage) || meleeDamage <= 0.0F) return null;
        float multiplier = proc ? (inferno ? 1.75F : DAMAGE_MULTIPLIER) : 1.0F;
        float fireBase = meleeDamage * multiplier;
        debug(player, (proc ? (inferno ? "Inferno Mirage" : "Flame Mirage") : "Kitsune Fire")
                + " | KK melee: " + meleeDamage + " | Fire base: " + fireBase);
        boolean accepted = ElementalDamageConversion.hurtAsFire(player, target, fireBase);
        if (accepted && state != null) {
            if (proc) {
                state.outgoingHits = 0;
                state.offensiveReadyAt = now + (inferno ? 30 : OFFENSIVE_COOLDOWN);
                boolean moved = teleportBehind(player, target);
                if (target.isAlive()) target.igniteForSeconds(inferno ? 5 : FIRE_DURATION);
                debug(player, (inferno ? "OFFENSIVE INFERNO MIRAGE" : "OFFENSIVE MIRAGE")
                        + " | Fire base: " + fireBase + " | Teleport: " + moved);
            } else if (inferno) {
                state.outgoingHits = Math.min(threshold - 1, state.outgoingHits + 1);
                debug(player, "Inferno charge: " + state.outgoingHits + "/" + threshold);
            }
        }
        // Never replay the physical hit, even when the replacement is rejected.
        playMirageSound(player, inferno, true);
        return accepted;
    }

    private static Vec3 findDestination(ServerPlayer player, LivingEntity target) {
        if (!(player.level() instanceof ServerLevel level)) return null;
        double yaw = Math.toRadians(target.yBodyRot);
        double distance = Math.max(3.0D, target.getBbWidth() / 2.0D + 2.0D);
        double x = target.getX() + Math.sin(yaw) * distance;
        double z = target.getZ() - Math.cos(yaw) * distance;
        for (int offset : new int[]{0, 1, -1, 2, -2}) {
            Vec3 destination = new Vec3(x, target.getY() + offset, z);
            if (isSafeDestination(player, level, destination)) return destination;
        }
        return null;
    }

    public static boolean teleportBehind(ServerPlayer player, LivingEntity target) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        Vec3 destination = findDestination(player, target);
        if (destination == null) return false;
        Vec3 origin = player.position();
        FlameMirageAfterimageEntity afterimage = FlameMirageAfterimageEntity.capture(player, level);
        player.teleportTo(destination.x, destination.y, destination.z);
        if (player.position().distanceToSqr(destination) > 0.25D) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        level.addFreshEntity(afterimage);
        spawnMirageParticles(level, origin);
        spawnMirageParticles(level, player.position());
        return true;
    }

    private static boolean isSafeDestination(ServerPlayer player, ServerLevel level, Vec3 destination) {
        BlockPos pos = BlockPos.containing(destination);
        if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        AABB box = player.getBoundingBox().move(destination.subtract(player.position()));
        if (!level.noCollision(player, box) || level.containsAnyLiquid(box)) return false;
        BlockPos floor = pos.below();
        return level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
    }

    private static void spawnMirageParticles(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.9D, pos.z, 25, 0.3D, 0.6D, 0.3D, 0.025D);
        level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y + 0.9D, pos.z, 15, 0.25D, 0.5D, 0.25D, 0.015D);
    }

    private static void debug(ServerPlayer player, String message) {
        if (DEBUG) player.sendSystemMessage(Component.literal("[Flame Mirage] " + message));
    }

    private static void playMirageSound(
            ServerPlayer player,
            boolean inferno,
            boolean offensive
    ) {
        float pitch = inferno ? 0.75F : 1.25F;

        player.level().playSound(
                null,
                player.blockPosition(),
                SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS,
                0.85F,
                pitch
        );

        if (offensive) {
            player.level().playSound(
                    null,
                    player.blockPosition(),
                    SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS,
                    0.75F,
                    inferno ? 0.8F : 1.2F
            );
        }
    }
}
