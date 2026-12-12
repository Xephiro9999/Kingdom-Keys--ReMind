package online.remind.remind.handler;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;
import online.remind.remind.ability.ModAbilitiesRM;
import online.remind.remind.driveform.ModDriveFormsRM;
import net.minecraft.network.chat.Component;
import java.util.Map;
import java.util.WeakHashMap;

public final class TrickHandler {
    private TrickHandler() {}
    private static final double RANGE = 12.0;
    private static final int[] COOLDOWNS = {0, 60, 50, 40, 30};
    private static final double[] COST = {0, .20, .15, .10, .05};
    private static final Map<ServerPlayer, Long> READY = new WeakHashMap<>();

    public static int getLevel(PlayerData data) {
        if (data == null) return 0;
        int equipped = data.getGrowthAbilityLevel(ModAbilitiesRM.TRICK.location());
        if (data.isFormActive(ModDriveFormsRM.KITSUNES_RAGE)) {
            int formLevel = data.getDriveFormLevel(ModDriveFormsRM.KITSUNES_RAGE.location());
            // Standard KH form progression: I at 1, II at 3, III at 5, IV at 7.
            return Math.min(4, Math.max(1, (formLevel + 1) / 2));
        }
        return Math.min(4, Math.max(0, equipped));
    }

    public static int getCooldown(int level) {
        return COOLDOWNS[Math.max(0, Math.min(4, level))];
    }

    public static void tryTrick(ServerPlayer player) {
        PlayerData data = PlayerData.get(player);
        int level = getLevel(data);
        debug(player, "Server packet received | Level: " + level);
        if (level == 0 || !player.isAlive() || player.isSpectator() || player.isPassenger()) { debug(player, "Not eligible"); return; }
        long now = player.getServer().overworld().getGameTime();
        if (now < READY.getOrDefault(player, 0L)) { debug(player, "Server cooldown"); return; }
        double fraction = COST[level];
        double cost = data.getMaxMP() * fraction;
        double mp = data.getMP();
        if (!Double.isFinite(cost) || cost <= 0 || !Double.isFinite(mp)) return;
        // Native recharge MP is not spendable. Outside recharge, insufficient MP
        // also switches to HP. HP payment is a full percentage of maximum health.
        boolean useHP = data.getRecharge() || mp < cost;
        float hpCost = (float) (player.getMaxHealth() * fraction);
        if (useHP && (!Float.isFinite(hpCost) || hpCost <= 0 || player.getHealth() - hpCost < 1.0F)) {
            debug(player, "Insufficient HP for Trick");
            return;
        }
        LivingEntity target = findTarget(player);
        if (target == null) { debug(player, "No valid target in range / crosshair"); return; }
        if (!FlameMirageHandler.teleportBehind(player, target)) { debug(player, "No safe teleport destination"); return; }
        if (useHP) {
            player.setHealth(Math.max(1.0F, player.getHealth() - hpCost));
        } else {
            data.setMP(Math.max(0, mp - cost));
        }
        READY.put(player, now + getCooldown(level));
        debug(player, "Success | " + (useHP ? "HP cost: " + hpCost : "MP cost: " + cost));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.5F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7F, 1.5F);
        PacketHandler.sendTo(new SCSyncPlayerData(player), player);
    }

    private static void debug(ServerPlayer player, String message) {
        //player.sendSystemMessage(Component.literal("[Trick] " + message));
    }

    private static LivingEntity findTarget(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        LivingEntity best = null;
        double bestScore = -1;
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(RANGE))) {
            if (!FlameMirageHandler.validTarget(player, target) || target.isSpectator()
                    || player.distanceToSqr(target) > RANGE * RANGE || !player.hasLineOfSight(target)) continue;
            Vec3 offset = target.getBoundingBox().getCenter().subtract(eye);
            double dot = look.dot(offset.normalize());
            if (dot < 0.94) continue;
            double score = dot - 0.005 * offset.length();
            if (score > bestScore) { best = target; bestScore = score; }
        }
        return best;
    }
}
