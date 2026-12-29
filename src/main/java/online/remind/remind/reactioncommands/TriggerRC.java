package online.remind.remind.reactioncommands;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import online.kingdomkeys.kingdomkeys.damagesource.StopDamageSource;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;
import online.kingdomkeys.kingdomkeys.reactioncommands.ReactionCommand;
import online.kingdomkeys.kingdomkeys.util.Utils;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.driveform.ModDriveFormsRM;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.entity.enemies.data.MonsterDefenseLoader;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public class TriggerRC extends ReactionCommand {

    private static final ResourceLocation RC_ID =
            ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID, "rc_trigger");
    private static final ResourceLocation ABILITY_ID =
            ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID, "ability_squall");
    private static final ResourceLocation HIT_SOUND =
            ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID, "gunblade_trigger");

    private static final int WINDOW_TICKS = 5;
    private static final float BONUS_MULTIPLIER = 0.50F;
    private static final float AUTO_TRIGGER_MULTIPLIER = 0.25F;
    private static final boolean DEBUG = true;

    private static final Set<String> GUNBLADES = Set.of(
            "revolver", "shear_trigger", "cutting_trigger",
            "flame_saber", "twin_lance", "punishment", "lion_heart"
    );

    // Server-only. Readiness on the client is synchronized by TRIGGER_WINDOW.
    private static final Map<ServerPlayer, PendingHit> HITS = new WeakHashMap<>();

    private record PendingHit(
            ResourceLocation dimension, UUID target, ItemStack weapon,
            int slot, float damage, long openedAt, long expiresAt
    ) {}

    public TriggerRC(ResourceLocation registryName, boolean constantCheck) {
        // Same as Exceed: constant checking, until the timing effect disappears.
        super(registryName, true, -1, 0xFFD700);
    }

    public TriggerRC(ResourceLocation registryName, boolean constantCheck, int duration, int color) {
        this(registryName, constantCheck);
    }

    public TriggerRC(ResourceLocation registryName) {
        this(registryName, true);
    }

    private static final ThreadLocal<TriggerDamage> TRIGGER_DAMAGE =
            new ThreadLocal<>();

    private record TriggerDamage(
            DamageSource source,
            LivingEntity target,
            float amount
    ) {}

    public static boolean isGunblade(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return KingdomKeysReMind.MODID.equals(id.getNamespace())
                && GUNBLADES.contains(id.getPath());
    }

    private static boolean hasTrigger(Player player) {
        PlayerData data = PlayerData.get(player);
        return data != null && data.isAbilityEquipped(ABILITY_ID);
    }

    private static boolean isAutoTrigger(Player player) {
        PlayerData data = PlayerData.get(player);
        return data != null && data.isFormActive(ModDriveFormsRM.GUNBREAKER);
    }

    public static void clearForFinish(ServerPlayer player) {
        HITS.remove(player);
        player.removeEffect(ModMobEffectsRM.TRIGGER_WINDOW);
        PlayerData data = PlayerData.get(player);
        if (data != null) {
            data.removeReactionCommand(RC_ID);
            data.removeReactionCommand(ResourceLocation.fromNamespaceAndPath("kkremind", "rc_gunbreaker"));
            PacketHandler.sendTo(new SCSyncPlayerData(player), player);
        }
    }

    public static void onMeleeDamage(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) return;
        if (online.remind.remind.gunbreaker.GunbreakerFinish.active(player)) return;

        ItemStack weapon = player.getMainHandItem();
        if (!isGunblade(weapon)) return;

        LivingEntity target = event.getEntity();
        float damage = event.getNewDamage();

        if (DEBUG) {
            KingdomKeysReMind.LOGGER.info(
                    "[Trigger] hit source={} direct={} ability={} damage={} targetAlive={}",
                    source.getMsgId(), source.getDirectEntity() == player,
                    hasTrigger(player), damage, target.isAlive()
            );
        }

        if (source instanceof StopDamageSource
                || source.getDirectEntity() != player
                || !"player".equals(source.getMsgId())
                || (!hasTrigger(player) && !isAutoTrigger(player))
                || !player.isAlive()
                || !target.isAlive()
                || target == player
                || !Utils.canHarm(player, target)
                || !Float.isFinite(damage)
                || damage <= 0.0F) {
            return;
        }

        PlayerData data = PlayerData.get(player);
        if (data == null) return;

        if (isAutoTrigger(player)) {

            HITS.remove(player);

            boolean hadWindow = player.removeEffect(ModMobEffectsRM.TRIGGER_WINDOW);
            boolean hadRC = data.getReactionCommands().containsKey(RC_ID);

            if (hadRC) {
                data.removeReactionCommand(RC_ID);
            }

            if (hadWindow || hadRC) {
                PacketHandler.sendTo(new SCSyncPlayerData(player), player);
            }

            executeTrigger(player, target, damage);
            return;
        }

        long now = player.level().getGameTime();
        PendingHit previous = HITS.get(player);
        if (previous != null && previous.openedAt() == now
                && previous.dimension().equals(player.level().dimension().location())) return;

        HITS.put(player, new PendingHit(
                player.level().dimension().location(), target.getUUID(), weapon,
                player.getInventory().selected, damage, now, now + WINDOW_TICKS
        ));

        // This effect synchronizes to the client automatically, like Exceed's window.
        player.addEffect(new MobEffectInstance(
                ModMobEffectsRM.TRIGGER_WINDOW, WINDOW_TICKS, 0,
                false, false, false
        ));

        // Also publish the RC right away, rather than waiting for the next tick.
        data.addReactionCommand(RC_ID, player);
        PacketHandler.sendTo(new SCSyncPlayerData(player), player);

        if (DEBUG) KingdomKeysReMind.LOGGER.info("[Trigger] window opened; RC present={}",
                data.getReactionCommands().containsKey(RC_ID));
    }

    private static LivingEntity resolveTarget(ServerPlayer player, PendingHit hit) {
        if (hit == null || !player.isAlive()
                || !hit.dimension().equals(player.level().dimension().location())
                || player.level().getGameTime() >= hit.expiresAt()
                || player.getInventory().selected != hit.slot()
                || player.getMainHandItem() != hit.weapon()
                || !isGunblade(player.getMainHandItem()) || !hasTrigger(player)) return null;

        Entity entity = player.serverLevel().getEntity(hit.target());
        if (!(entity instanceof LivingEntity target)
                || !target.isAlive()
                || target == player
                || !Utils.canHarm(player, target)) {
            return null;
        }

        return target;
    }

    @Override
    public boolean conditionsToAppear(Player player, LivingEntity livingEntity) {
        if (isAutoTrigger(player)
                || !player.isAlive()
                || !player.hasEffect(ModMobEffectsRM.TRIGGER_WINDOW)
                || !isGunblade(player.getMainHandItem())
                || !hasTrigger(player)) {
            if (player instanceof ServerPlayer serverPlayer) {
                HITS.remove(serverPlayer);
                if (serverPlayer.hasEffect(ModMobEffectsRM.TRIGGER_WINDOW)) {
                    serverPlayer.removeEffect(ModMobEffectsRM.TRIGGER_WINDOW);
                }
            }
            return false;
        }

        // Client reads the synchronized effect; never needs the server's hit record.
        if (!(player instanceof ServerPlayer serverPlayer)) return true;

        if (resolveTarget(serverPlayer, HITS.get(serverPlayer)) == null) {
            HITS.remove(serverPlayer);
            serverPlayer.removeEffect(ModMobEffectsRM.TRIGGER_WINDOW);
            return false;
        }
        return true;
    }

    // Both manual and automatic bonuses are based on an already mitigated hit.
    public static boolean isTriggerDamage(DamageSource source, LivingEntity target) {
        TriggerDamage trigger = TRIGGER_DAMAGE.get();
        return trigger != null && source == trigger.source() && target == trigger.target();
    }

    public static void onTriggerDamagePre(LivingDamageEvent.Pre event) {
        TriggerDamage trigger = TRIGGER_DAMAGE.get();

        if (trigger == null
                || event.getSource() != trigger.source()
                || event.getEntity() != trigger.target()
                || event.getNewDamage() <= 0.0F) {
            return;
        }

        event.setNewDamage(trigger.amount());
    }

    @Override
    public void onUse(Player player, LivingEntity livingEntity,
                      LivingEntity lockedOnEntity) {

        if (!(player instanceof ServerPlayer serverPlayer)) return;

        PlayerData data = PlayerData.get(player);

        if (data == null || isAutoTrigger(player)
                || !player.hasEffect(ModMobEffectsRM.TRIGGER_WINDOW)) return;

        PendingHit hit = HITS.remove(serverPlayer);

        player.removeEffect(ModMobEffectsRM.TRIGGER_WINDOW);
        data.removeReactionCommand(getRegistryName());

        LivingEntity target = resolveTarget(serverPlayer, hit);

        if (target != null) {
            executeTrigger(serverPlayer, target, hit.damage());
        }

        PacketHandler.sendTo(new SCSyncPlayerData(serverPlayer), serverPlayer);
    }

    private static void executeTrigger(ServerPlayer player,
                                       LivingEntity target,
                                       float damage) {

        if (!target.isAlive()) return;

        float bonus = damage * (isAutoTrigger(player)
                ? AUTO_TRIGGER_MULTIPLIER
                : BONUS_MULTIPLIER);

        DamageSource source = new StopDamageSource(
                player.damageSources().playerAttack(player).typeHolder(),
                player
        );

        int oldInvulnerability = target.invulnerableTime;
        boolean landed;

        try {
            TRIGGER_DAMAGE.set(new TriggerDamage(source, target, bonus));

            target.invulnerableTime = 0;
            landed = target.hurt(source, bonus);
        } finally {
            TRIGGER_DAMAGE.remove();

            target.invulnerableTime = Math.max(
                    oldInvulnerability,
                    target.invulnerableTime
            );
        }

        if (landed) {
            ServerLevel level = player.serverLevel();

            BuiltInRegistries.SOUND_EVENT.getOptional(HIT_SOUND).ifPresent(sound ->
                    level.playSound(null, target.blockPosition(), sound,
                            SoundSource.PLAYERS, 1.0F, 1.0F));

            level.sendParticles(ParticleTypes.CRIT, target.getX(),
                    target.getY() + target.getBbHeight() * 0.55D,
                    target.getZ(), 16, 0.3D, 0.3D, 0.3D, 0.15D);

            level.sendParticles(ParticleTypes.FLAME, target.getX(),
                    target.getY() + target.getBbHeight() * 0.55D,
                    target.getZ(), 16, 0.3D, 0.3D, 0.3D, 0.15D);

            level.sendParticles(ParticleTypes.SMOKE, target.getX(),
                    target.getY() + target.getBbHeight() * 0.55D,
                    target.getZ(), 6, 0.18D, 0.18D, 0.18D, 0.04D);
        }

        if (DEBUG) {
            KingdomKeysReMind.LOGGER.info(
                    "[Trigger] bonus={} landed={}", bonus, landed
            );
        }
    }

    @Override
    public SoundEvent getUseSound(Player player, LivingEntity target) {
        return null;
    }
}
