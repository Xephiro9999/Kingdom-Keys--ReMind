package online.remind.remind.finishcommands;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.lib.DamageCalculation;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.capabilities.ModDataRM;
import online.remind.remind.driveform.ModDriveFormsRM;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.handler.ScriptedAttackDamageHandler;
import online.remind.remind.network.PacketHandlerRM;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID)
public final class RagingBurstSequence {
    private RagingBurstSequence() {}
    // 107 source frames at 30 fps, rounded up for the server.
    private static final int END = 72, LOCK = 9;
    private static final int[] HITS = {20,27,44,48,52,56,60};
    private static final double RADIUS = 5;
    private static final DustParticleOptions INK = new DustParticleOptions(new Vector3f(.009F,.001F,.015F),2F);
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(.94F,.012F,.035F),1.1F);
    private static final Map<UUID, Cast> ACTIVE = new HashMap<>();

    private static final class Cast {
        final ServerPlayer owner;
        final long start;
        final float power;
        final Map<UUID,DamageSource> landed = new HashMap<>();
        final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
        int next;
        Cast(ServerPlayer p) {
            owner = p;
            start = p.level().getGameTime();
            dimension = p.level().dimension();
            power = DamageCalculation.getMagicDamage(p) + .25F * DamageCalculation.getStrengthDamage(p);
        }
    }

    public static boolean active(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static void start(ServerPlayer p) {
        if (active(p) || !p.addEffect(new MobEffectInstance(ModMobEffectsRM.RM_ANIMATION_LOCK,
                END+3, LOCK, false, false, false))) return;
        // Keep a nearly empty gauge alive only while the command owns the lock.
        holdGauge(PlayerData.get(p));
        ACTIVE.put(p.getUUID(),new Cast(p));
        var global = ModDataRM.getGlobal(p);
        global.setRCCooldownTicks(END+20);
        PacketHandlerRM.syncGlobalToAllAround(p,global);
        p.invulnerableTime = Math.max(p.invulnerableTime,20);
        if (ModList.get().isLoaded("epicfight"))
            online.remind.remind.integration.epicfight.init.EpicFightIntegrationRM.playBurst(p);
        p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.BEACON_POWER_SELECT,SoundSource.PLAYERS,.8F,.55F);
    }

    private static void holdGauge(PlayerData data) {
        if (data.getFP()<3) data.setFP(3);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Cast cast = ACTIVE.get(p.getUUID());
        if (cast == null) return;
        var data = PlayerData.get(p);
        var lock = p.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        int age = (int)(p.level().getGameTime()-cast.start);
        if (cast.owner != p || !p.isAlive() || p.isSpectator() || p.isPassenger()
                || p.level().dimension()!=cast.dimension || lock==null || lock.getAmplifier()!=LOCK
                || data==null || !data.isFormActive(ModDriveFormsRM.RAGE) || age>=END) {
            end(cast);
            return;
        }
        holdGauge(data);
        p.setDeltaMovement(0,0,0);
        p.fallDistance=0;
        if (age%2==0 && age<=60) orbit(p,age);
        if (cast.next<HITS.length && age>=HITS[cast.next]) pulse(p,cast,cast.next++);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && active(p)) end(ACTIVE.get(p.getUUID()));
    }

    private static void end(Cast cast) {
        var p=cast.owner;
        ACTIVE.remove(p.getUUID());
        var lock=p.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (lock!=null && lock.getAmplifier()==LOCK) p.removeEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        var data=PlayerData.get(p);
        if (data!=null && data.isFormActive(ModDriveFormsRM.RAGE)) {
            data.setFP(0);
            // Do not sync an active form with no level to Kingdom Keys' Drive GUI.
            if (data.getDriveFormMap().get(data.getActiveDriveForm()) == null) {
                data.setActiveDriveForm(online.kingdomkeys.kingdomkeys.driveform.DriveForm.NONE);
            }
            var global=ModDataRM.getGlobal(p);
            global.setRiskchargeCount(0);
            PacketHandlerRM.syncGlobalToAllAround(p,global);
            PacketHandler.sendTo(new SCSyncPlayerData(p),p);
        }
    }

    private static void pulse(ServerPlayer p,Cast cast,int index) {
        boolean pillar=index<2;
        boolean last=index==HITS.length-1;
        var level=p.serverLevel();
        level.playSound(null,p.blockPosition(),last ? SoundEvents.GENERIC_EXPLODE.value() :
                SoundEvents.FIREWORK_ROCKET_BLAST,SoundSource.PLAYERS,last?1F:.55F,pillar?.65F:1.45F-index*.105F);
        for (int i=0;i<10;i++) {
            double angle=i*Math.PI/5+index*.34;
            double r=pillar ? 1.4+index*1.5 : RADIUS*(index-1)/5.0;
            double x=p.getX()+r*Math.cos(angle),z=p.getZ()+r*Math.sin(angle);
            if (pillar) {
                level.sendParticles(INK,x,p.getY()+1.4,z,22,.19,.92,.19,.02);
                level.sendParticles(RED,x,p.getY()+1.4,z,14,.06,.85,.06,.02);
            } else {
                level.sendParticles(ParticleTypes.SQUID_INK,x,p.getY()+1,z,9,.23,.35,.23,.14);
                level.sendParticles(RED,x,p.getY()+1,z,12,.35,.35,.35,.06);
                level.sendParticles(ParticleTypes.FIREWORK,x,p.getY()+1,z,last?10:3,.12,.24,.12,last?.32:.12);
            }
        }
        // KH3 relative weights. Keep the original total damage per target.
        float damage=cast.power*(pillar?.2F:.5F)/2.9F;
        for (LivingEntity target:level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(RADIUS),
                entity->FinishCombat.canHit(p,entity,RADIUS))) {
            if (target instanceof Player other && !p.canHarmPlayer(other)) continue;
            DamageSource previous=cast.landed.get(target.getUUID());
            DamageSource source=KKDamageTypes.getElementalDamage(KKDamageTypes.DARKNESS,target,p);
            int cooldown=target.invulnerableTime;
            // Only chain through the hurt cooldown left by this cast.
            boolean repeat=previous!=null && previous==target.getLastDamageSource();
            if (repeat) target.invulnerableTime=0;
            boolean hit;
            try {
                hit=ScriptedAttackDamageHandler.hurt(()->target.hurt(source,damage));
            } finally {
                if (repeat) target.invulnerableTime=Math.max(cooldown,target.invulnerableTime);
            }
            if (!hit) continue;
            cast.landed.put(target.getUUID(),source);
            if (previous==null) {
                var data=PlayerData.get(p);
                var form=data.getActiveDriveForm();
                // A temporary transformation can be active before its XP entry exists.
                if (data.getDriveFormMap().get(form) != null) {
                    data.setDriveFormExp(p,form,data.getDriveFormExp(form)+1);
                }
                p.heal(cast.power*.01F);
            }
        }
    }

    private static void orbit(ServerPlayer p,int age) {
        double radius=age<20 ? .5+age*.09 : age<44 ? 2.3-(age-20)*.075 : .5+(age-44)*.26;
        for(int i=0;i<6;i++){
            double a=i*Math.PI/3+age*.21;
            double x=p.getX()+radius*Math.cos(a), z=p.getZ()+radius*Math.sin(a);
            double y=p.getY()+1.25+.65*Math.sin(a*2+age*.13);
            p.serverLevel().sendParticles(INK,x,y,z,8,.10,.10,.10,.01);
            p.serverLevel().sendParticles(RED,x,y,z,2,.04,.04,.04,.01);
        }
    }
}
