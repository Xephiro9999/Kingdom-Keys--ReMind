package online.remind.remind.handler;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import online.remind.remind.driveform.ModDriveFormsRM;
import net.minecraft.network.chat.Component;
import online.kingdomkeys.kingdomkeys.api.event.MagicSpellCastEvent;
import online.kingdomkeys.kingdomkeys.client.sound.ModSounds;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;

import java.util.Map;
import java.util.WeakHashMap;

public final class KitsunesRageHandler {
    // Match this ID to the actual registered form (ModDriveFormsRM).
    public static final ResourceLocation FORM_ID =
            ModDriveFormsRM.KITSUNES_RAGE.location();
    private static final double MP_DRAIN_PER_SECOND = 0.03;
    private static final double MP_RECOVERY_PER_SECOND = 0.02;
    private static final double HP_DRAIN_PER_SECOND = 0.02;
    private static final int RECOVERY_DELAY = 40;
    private static final double MOVEMENT_EPSILON_SQR = 0.0001;
    private static final boolean DEBUG = false;
    private final Map<ServerPlayer, State> states = new WeakHashMap<>();

    private static final class State {
        Vec3 lastPosition;
        Object lastDimension;
        int stillTicks;
        int movingTicks;
        boolean dirty;
        double unpaidMPTicks;
    }

    public static boolean isActive(PlayerData data) {
        return data != null && FORM_ID.equals(data.getActiveDriveForm());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerData data = PlayerData.get(player);
        if (!isActive(data) || !player.isAlive() || player.isSpectator()) {
            State old = states.remove(player);
            if (old != null && data != null) {
                if (data.getMP() <= 0 && data.getMaxMP() > 0) data.setRecharge(true);
                PacketHandler.sendTo(new SCSyncPlayerData(player), player);
            }
            return;
        }
        State state = states.computeIfAbsent(player, ignored -> {
            if (DEBUG) player.sendSystemMessage(Component.literal("[Kitsune] Resource tick active"));
            return new State();
        });
        Vec3 position = player.position();
        Object dimension = player.level().dimension();
        if (data.getRecharge()) {
            data.setRecharge(false);
            state.dirty = true;
        }
        if (state.lastPosition == null || !dimension.equals(state.lastDimension)) {
            state.lastPosition = position;
            state.lastDimension = dimension;
            state.stillTicks = 0;
            if (state.dirty) {
                PacketHandler.sendTo(new SCSyncPlayerData(player), player);
                state.dirty = false;
            }
            return;
        }
        boolean moving = position.subtract(state.lastPosition).horizontalDistanceSqr()
                > MOVEMENT_EPSILON_SQR;
        state.lastPosition = position;
        state.lastDimension = dimension;
        double maxMP = Math.max(0, data.getMaxMP());
        double oldMP = Math.max(0, Math.min(maxMP, data.getMP()));
        double newMP = oldMP;
        if (moving) {
            state.movingTicks++;
            state.stillTicks = 0;
            double cost = maxMP * MP_DRAIN_PER_SECOND / 20.0;
            newMP = Math.max(0, oldMP - cost);
            // Charge HP for the unpaid portion of this tick, including when MP is empty.
            double hpFraction = cost > 0 ? Math.max(0, cost - oldMP) / cost : 1.0;
            if (hpFraction > 0 && !player.isCreative()) {
                // Accumulate only the portion of movement not paid for by MP.
                // Batch health changes to avoid repeated client hurt-camera feedback.
                state.unpaidMPTicks += hpFraction;
                if (state.unpaidMPTicks >= 20.0) {
                    state.unpaidMPTicks -= 20.0;
                    float hpCost = (float) (player.getMaxHealth() * HP_DRAIN_PER_SECOND);
                    float currentHP = player.getHealth();
                    if (currentHP > 1.0F) {
                        player.setHealth(Math.max(1.0F, currentHP - hpCost));
                    }
                }
            }
        } else {
            state.stillTicks = Math.min(RECOVERY_DELAY, state.stillTicks + 1);
            if (state.stillTicks >= RECOVERY_DELAY) {
                newMP = Math.min(maxMP, oldMP + maxMP * MP_RECOVERY_PER_SECOND / 20.0);
            }
        }
        if (Double.compare(data.getMP(), newMP) != 0) {
            data.setMP(newMP);
            state.dirty = true;
        }
        if (DEBUG && player.tickCount % 20 == 0) {
            player.sendSystemMessage(Component.literal(String.format(java.util.Locale.ROOT,
                    "[Kitsune] Moving ticks: %d | MP: %.3f -> %.3f / %.3f | Recharge: %s",
                    state.movingTicks, oldMP, data.getMP(), maxMP, data.getRecharge())));
            state.movingTicks = 0;
        }
        if (state.dirty && (player.tickCount % 5 == 0 || (oldMP > 0 && newMP == 0))) {
            PacketHandler.sendTo(new SCSyncPlayerData(player), player);
            state.dirty = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void blockMagic(MagicSpellCastEvent event) {
        if (!(event.getCaster() instanceof ServerPlayer player)) return;
        if (!isActive(PlayerData.get(player))) return;
        event.setCanceled(true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.error.get(), SoundSource.PLAYERS, 1F, 1F);
    }
}
