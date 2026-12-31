package online.remind.remind.gunbreaker;

import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import online.remind.remind.client.sound.ModSoundsRM;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.driveform.DriveForm;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;
import online.kingdomkeys.kingdomkeys.util.Utils;
import online.remind.remind.capabilities.ModDataRM;
import online.remind.remind.driveform.ModDriveFormsRM;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.handler.ScriptedAttackDamageHandler;
import online.remind.remind.network.PacketHandlerRM;
import online.remind.remind.reactioncommands.TriggerRC;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import static online.remind.remind.gunbreaker.BurstTiming.*;

@EventBusSubscriber(modid = "kkremind")
public final class GunbreakerFinish {
    private GunbreakerFinish() {}
    private static final int LOCK = 26;
    private static int nextId;
    private static final Map<ServerPlayer, Run> RUNS = new HashMap<>();

    // Optional integration installs this during animation registration.
    public interface Motion {
        boolean play(ServerPlayer player, boolean lion);
        void stop(ServerPlayer player, boolean lion);
    }
    public static Motion motion;

    private static final class Run {
        final int id = ++nextId;
        final LivingEntity target;
        final ItemStack weapon;
        final Score score = new Score();
        final float power;
        final int latency;
        int tick, swings, lastPress = -1;
        boolean animated, lion, released;

        Run(ServerPlayer p, LivingEntity target, PlayerData data) {
            this.target = target;
            weapon = p.getMainHandItem();
            power = Math.max(1F,(data.getMagic(true) + data.getStrength(true)) * .5F);
            latency = Math.clamp(Math.round(p.connection.latency() / 50F),0,2);
        }

        void cue(ServerPlayer p, int kind) {
            var packet = new BurstNetwork.Cue(p.getId(),id,tick,kind);
            if (kind > 0) PacketDistributor.sendToPlayer(p,packet);
            else PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,packet);
        }

        void sync(ServerPlayer p) {
            PacketDistributor.sendToPlayer(p, new BurstNetwork.Status(id,tick,score.attempted(),
                    score.hits(),target.getId()));
        }
    }

    public static boolean active(Player player) {
        return player instanceof ServerPlayer p && RUNS.containsKey(p);
    }

    private static boolean valid(ServerPlayer p, LivingEntity t, double range) {
        return t != null && t != p && t.level() == p.level() && t.isAlive() && !t.isRemoved()
                && !t.isSpectator() && !p.isAlliedTo(t) && p.distanceToSqr(t) <= range * range
                && (!(t instanceof Player other) || p.canHarmPlayer(other))
                && Utils.canHarm(p,t) && p.hasLineOfSight(t);
    }

    private static double aim(ServerPlayer p, LivingEntity t) {
        return p.getLookAngle().dot(t.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize());
    }

    public static void start(ServerPlayer p, LivingEntity selected, LivingEntity locked) {
        var data = PlayerData.get(p);
        var global = ModDataRM.getGlobal(p);
        if (active(p) || data == null || global == null || !p.isAlive() || p.isSpectator()
                || p.isPassenger() || !data.isFormActive(ModDriveFormsRM.GUNBREAKER)
                || p.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)) return;
        if (!TriggerRC.isGunblade(p.getMainHandItem())) {
            p.displayClientMessage(Component.literal("Equip a Gunblade to use Renzokuken"),true);
            return;
        }
        LivingEntity target = valid(p,locked,5) ? locked : valid(p,selected,5) ? selected :
                p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(5),
                    t -> valid(p,t,5) && aim(p,t) > .42).stream()
                .max(Comparator.comparingDouble(t -> aim(p,t) - p.distanceTo(t)*.035)).orElse(null);
        if (target == null) {
            p.displayClientMessage(Component.literal("Face a target within 5 blocks"),true);
            return;
        }

        Run run = new Run(p,target,data);
        if (!p.addEffect(new MobEffectInstance(ModMobEffectsRM.RM_ANIMATION_LOCK,
                END+10,LOCK,false,false,false))) return;
        RUNS.put(p,run);
        // Kingdom Keys drains FP independently of the style timer during the cinematic.
        if (data.getFP() < 3) data.setFP(3);
        TriggerRC.clearForFinish(p);
        global.setSituationValue(0);
        global.setStyle("NONE");
        global.setStyleTicks(END+10);
        PacketHandlerRM.syncGlobalToAllAround(p,global);
        p.lookAt(Anchor.EYES,target.getEyePosition());
        run.animated = motion != null && motion.play(p,false);
        run.sync(p);
    }

    public static void press(ServerPlayer p,int id) {
        Run r = RUNS.get(p);
        if (r == null || r.id != id || r.tick == r.lastPress || r.tick >= LION) return;
        r.lastPress = r.tick;
        if (r.score.press(r.tick-r.latency)) r.sync(p);
    }

    private static boolean ownsLock(ServerPlayer p) {
        var lock = p.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        return lock != null && lock.getAmplifier() == LOCK;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Run r = RUNS.get(p);
        if (r == null) return;
        int t = ++r.tick;
        var data = PlayerData.get(p);
        LivingEntity target = r.target;
        if (!p.isAlive() || p.isSpectator() || p.isPassenger() || p.isRemoved()
                || !ownsLock(p) || data == null || !data.isFormActive(ModDriveFormsRM.GUNBREAKER)
                || p.getMainHandItem() != r.weapon || !TriggerRC.isGunblade(r.weapon)
                || (!r.released && !valid(p,target,6)) || t >= END) {
            finish(p,true);
            return;
        }
        // Only sustain an active Gunbreaker cast that still owns the lock.
        if (data.getFP() < 3) data.setFP(3);
        if (t == LION) {
            if (!r.score.perfect()) {
                finish(p,true);
                return;
            }
            r.lion = true;
            r.cue(p,0);
            r.animated = motion != null && motion.play(p,true);
            r.sync(p);
            p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.BEACON_ACTIVATE,
                    SoundSource.PLAYERS,.7F,1.6F);
        }
        if (r.released) return;
        if (t % 20 == 0) r.sync(p);
        // Follow with ordinary collision-aware velocity. Never set persistent flight or gravity flags.
        Vec3 gap = target.position().subtract(p.position());
        double stand = 1.45 + target.getBbWidth() * .5;
        Vec3 step = new Vec3(gap.x,0,gap.z).normalize()
                .scale(Math.clamp((gap.horizontalDistance()-stand)*.35,0,.38));
        p.setDeltaMovement(step.x,Math.clamp(gap.y*.25,-.2,.2),step.z);
        p.hurtMarked = true;
        p.fallDistance = 0;
        if (!(target instanceof Player) && target.isPushable()) {
            target.setDeltaMovement(target.getDeltaMovement().multiply(.18,.25,.18));
        }
        if (t % 5 == 0) p.lookAt(Anchor.EYES,target.getEyePosition());
        if (t == 5 || t == 13) strike(p,r,.12F,false,false);
        for (int i=0;i<COUNT;i++) {
            if (t == impact(i)) {
                boolean good = (r.score.hits() & (1<<i)) != 0;
                strike(p,r,good ? .27F : .16F,good,false);
            }
        }
        if (t == LION+70) strike(p,r,.6F,true,false);
        if (t == LION+82) {
            strike(p,r,1.4F,true,true);
            r.released = true;
            r.sync(p);
        }
        if (t % 2 == 0 && (t < GAUGE || t > LION)) {
            Vec3 tip = p.getEyePosition().add(p.getLookAngle().scale(1.25));
            p.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME,tip.x,tip.y,tip.z,4,.13,.13,.13,.012);
        }
    }

    private static void strike(ServerPlayer p,Run r,float multiplier,boolean trigger,boolean last) {
        LivingEntity target = r.target;
        if (!valid(p,target,3.6+target.getBbWidth()*.5)) return;
        if (!r.animated) {
            p.swing(InteractionHand.MAIN_HAND,true);
            // Trace a short alternating slash on clients without animation playback.
            Vec3 center = target.getBoundingBox().getCenter();
            Vec3 side = target.position().subtract(p.position()).cross(new Vec3(0,1,0)).normalize();
            double tilt = (r.swings++ & 1)==0 ? 1 : -1;
            for (int i=-5;i<=5;i++) {
                Vec3 point = center.add(side.scale(i*.17)).add(0,tilt*i*.14,0);
                p.serverLevel().sendParticles(ParticleTypes.END_ROD,point.x,point.y,point.z,1,0,0,0,.01);
            }
        }
        int cooldown = target.invulnerableTime;
        boolean hit;
        try {
            target.invulnerableTime = 0;
            hit = ScriptedAttackDamageHandler.hurt(() ->
                    target.hurt(p.damageSources().playerAttack(p),r.power*multiplier));
        } finally {
            target.invulnerableTime = Math.max(target.invulnerableTime,cooldown);
        }
        if (!hit) return;
        r.cue(p,last ? 3 : r.lion ? 2 : 1);
        Vec3 pos = target.getBoundingBox().getCenter();
        p.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK,pos.x,pos.y,pos.z,1,0,0,0,0);
        if (trigger) {
            p.serverLevel().sendParticles(ParticleTypes.EXPLOSION,pos.x,pos.y,pos.z,last ? 5 : 1,.25,.25,.25,0);
            p.serverLevel().playSound(null,target.blockPosition(),
                    last ? SoundEvents.GENERIC_EXPLODE.value() : ModSoundsRM.GUNBLADE_TRIGGER.get(),
                    SoundSource.PLAYERS,last ? .9F : .45F,last ? .8F : 1.0F);
        }
        if (last) {
            target.knockback(1.8,p.getX()-target.getX(),p.getZ()-target.getZ());
            target.hurtMarked=true;
        }
    }

    private static void finish(ServerPlayer p, boolean notify) {
        Run r = RUNS.remove(p);
        if (r == null) return;
        if (notify && r.lion) r.cue(p,-1);
        if (ownsLock(p)) p.removeEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (notify && r.animated && motion != null) motion.stop(p,r.lion);
        var data = PlayerData.get(p);
        var global = ModDataRM.getGlobal(p);
        if (data != null && data.isFormActive(ModDriveFormsRM.GUNBREAKER)) {
            data.addFP(-1000);
            data.setActiveDriveForm(DriveForm.NONE);
            if (global != null) {
                global.setSituationValue(0);
                global.setStyle("NONE");
                global.setStyleTicks(0);
                if (notify) PacketHandlerRM.syncGlobalToAllAround(p,global);
            }
            if (notify) PacketHandler.sendTo(new SCSyncPlayerData(p),p);
        }
        if (notify) PacketDistributor.sendToPlayer(p,new BurstNetwork.Status(r.id,-1,0,0,-1));
    }

    // The run stays active after target release until recovery finishes.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void guard(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !active(p)) return;
        var source = e.getSource();
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) return;
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) finish(p,true);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) finish(p,false);
    }
    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) finish(p,true);
    }
    @SubscribeEvent
    public static void shutdown(ServerStoppedEvent e) { RUNS.clear(); }
}
