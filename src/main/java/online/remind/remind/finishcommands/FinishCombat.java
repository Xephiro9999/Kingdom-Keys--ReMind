package online.remind.remind.finishcommands;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import online.kingdomkeys.kingdomkeys.data.WorldData;
import online.kingdomkeys.kingdomkeys.lib.Party;

final class FinishCombat {
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);

    private FinishCombat() {}

    static boolean canHit(ServerPlayer player, LivingEntity target, double radius) {
        return canHit(player, target, radius, true);
    }

    static boolean canHit(ServerPlayer player, LivingEntity target, double radius, boolean requireSight) {
        if (target == null || target == player || !target.isAlive() || target.isRemoved()
                || target.level() != player.level() || target.distanceToSqr(player) > radius * radius) {
            return false;
        }

        if (requireSight && !player.hasLineOfSight(target)) {
            return false;
        }

        if (target instanceof Player other && other.isSpectator()) {
            return false;
        }

        var server = player.getServer();
        if (server == null) {
            return false;
        }

        WorldData world = WorldData.get(server);
        Party party = world == null ? null : world.getPartyFromMember(player.getUUID());
        return party == null || party.getMember(target.getUUID()) == null || party.getFriendlyFire();
    }

    static Vec3 horizontal(Vec3 direction) {
        return horizontal(direction, FORWARD);
    }

    static Vec3 horizontal(Vec3 direction, Vec3 fallback) {
        Vec3 flat = new Vec3(direction.x, 0.0D, direction.z);
        return flat.lengthSqr() < 1.0E-6D ? fallback : flat.normalize();
    }

    static void pushAway(ServerPlayer player, LivingEntity target, double strength, double lift) {
        Vec3 away = horizontal(target.position().subtract(player.position()));
        target.push(away.x * strength, lift, away.z * strength);
        target.hurtMarked = true;
    }
}
