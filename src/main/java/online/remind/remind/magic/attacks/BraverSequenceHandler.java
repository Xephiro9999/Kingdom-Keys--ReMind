package online.remind.remind.magic.attacks;

import java.util.*;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.client.sound.ModSoundsRM;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.entity.attacks.CrossSlashEffectEntity;
import online.remind.remind.handler.ScriptedAttackDamageHandler;
import online.remind.remind.integration.BraverAnimationBridge;
import online.remind.remind.integration.CrossSlashAnimationBridge;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID)
public final class BraverSequenceHandler {
    private static final int LOCK = 17;
    private static final Map<UUID, Cast> ACTIVE = new HashMap<>();

    private static final class Cast {
        final ServerPlayer player;
        final LivingEntity target;
        final ServerLevel level;
        final boolean braver;
        final float damage;
        final Vec3 forward;
        CrossSlashEffectEntity mark;
        int age;
        int landingTick;
        net.minecraft.world.damagesource.DamageSource last;

        Cast(ServerPlayer p, LivingEntity t, float damage, boolean braver) {
            player=p;
            target=t;
            level=p.serverLevel();
            this.damage=damage;
            this.braver=braver;
            Vec3 delta=t.position().subtract(p.position()).multiply(1,0,1);
            forward=delta.lengthSqr()>.001 ? delta.normalize() : Vec3.directionFromRotation(0,p.getYRot());
        }
    }

    static boolean canStart(ServerPlayer p, LivingEntity t, boolean braver) {
        double range=braver ? 7 : 6;
        return p.isAlive() && !p.isSpectator() && !p.isPassenger() && !ACTIVE.containsKey(p.getUUID())
                && !p.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK) && t!=null && t!=p && t.isAlive()
                && t.level()==p.level() && !t.isSpectator() && !p.isAlliedTo(t)
                && (!(t instanceof ServerPlayer other) || p.canHarmPlayer(other))
                && p.distanceToSqr(t)<=range*range && p.hasLineOfSight(t)
                && (!braver || blinkPosition(new Cast(p,t,0,true))!=null);
    }

    public static void start(ServerPlayer p, LivingEntity t, float damage) {
        begin(p,t,damage,true);
    }

    static void begin(ServerPlayer p, LivingEntity t, float damage, boolean braver) {
        if (!canStart(p,t,braver)) return;
        var c=new Cast(p,t,damage,braver);
        Vec3 destination=braver ? blinkPosition(c) : null;
        if (braver && destination==null) return;
        if (!p.addEffect(new MobEffectInstance(ModMobEffectsRM.RM_ANIMATION_LOCK,
                braver ? 55 : 66,LOCK,false,false,false))) return;
        ACTIVE.put(p.getUUID(),c);
        p.lookAt(EntityAnchorArgument.Anchor.EYES,t.getEyePosition());
        if (braver) {
            p.teleportTo(destination.x,destination.y,destination.z);
            p.setOnGround(false);
            p.resetFallDistance();
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked=true;
            BraverAnimationBridge.play(p,2);
        }
        else {
            CrossSlashAnimationBridge.play(p,0);
            approach(c,8);
        }
    }

    // Keep the target inside the forward arc of 704B. Check the whole descent for ceilings.
    private static Vec3 blinkPosition(Cast c) {
        var p=c.player;
        var feet=c.target.position().subtract(c.forward.scale(1.05));
        var box=p.getBoundingBox().move(feet.subtract(p.position()));
        if (!c.level.getWorldBorder().isWithinBounds(box)) return null;
        for (double height=Math.min(4,c.target.getBbHeight()+1.5);height>=1.5;height-=.25) {
            var path=box.move(0,.05,0).expandTowards(0,height-.05,0);
            if (path.maxY<=c.level.getMaxBuildHeight() && c.level.noCollision(p,path))
                return feet.add(0,height,0);
        }
        return null;
    }

    private static void approach(Cast c,int remaining) {
        var p=c.player;
        double gap=c.target.position().subtract(p.position()).dot(c.forward)-1.25;
        double speed=Math.clamp(gap/remaining,0,1.2);
        p.setDeltaMovement(c.forward.scale(speed).add(0,p.getDeltaMovement().y,0));
        p.hurtMarked=true;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Cast c=ACTIVE.get(p.getUUID());
        if (c==null) return;
        var lock=p.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (p!=c.player || !p.isAlive() || p.isPassenger() || p.isSpectator() || p.level()!=c.level
                || lock==null || lock.getAmplifier()!=LOCK || (!c.braver && (!c.target.isAlive() || c.target.level()!=c.level))) {
            finish(c);
            return;
        }
        int t=++c.age;
        if (!c.braver) {
            if (t<8) approach(c,8-t);
            if (t==8) stopHorizontal(p);
            // 700A. Frame 6 is the preparation. Strike on 20, 39 and the 58-59 sweep.
            if (t==13) cross(c,1,.50F);
            if (t==26) cross(c,2,.55F);
            if (t==39) cross(c,3,.65F);
            if (t>=62) finish(c);
            return;
        }
        // 704B alone. The blade comes down on frames 14-16. Wait for ground contact.
        if (t<7 && !p.onGround()) {
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked=true;
        } else if (t==7 && !p.onGround()) {
            p.setDeltaMovement(0,-1.18,0);
            p.hurtMarked=true;
        }
        boolean validTarget=c.target.isAlive() && c.target.level()==c.level;
        if (t==9 && validTarget) spawnBraverSlashVfx(c.level,p,c.target);
        if (t<=19 && c.landingTick==0) {
            p.resetFallDistance();
            if (t>=8 && p.onGround()) {
                c.landingTick=t;
                BraverAnimationBridge.play(p,3);
                if (validTarget && strike(c,3,1F)) spawnBraverImpactVfx(c.level,c.target);
            }
        }
        // 704C has 45 samples at 30 fps. A missed landing still has a bounded timeout.
        if (c.landingTick>0 ? t-c.landingTick>=30 : t>=37) finish(c);
    }

    private static void stopHorizontal(ServerPlayer p) {
        p.setDeltaMovement(0,p.getDeltaMovement().y,0);
        p.hurtMarked=true;
    }

    // Local (right, forward, up) grip and blade-tip samples from the exported Tool_R.
    private static final double[][][] CUTS = {
        {{.36,.63,1.37,.60,.52,2.93},{.15,1.09,.34,.32,2.56,.90},{-.10,.78,-.16,-.03,2.36,-.19}},
        {{.53,.51,.57,1.78,-.25,-.03},{-.07,.84,1.04,.88,2.03,.63},{-.84,-.46,1.28,-2.18,-.17,2.06}},
        {{-.42,-.25,.49,1.07,.05,.93},{-.50,1.06,.51,-1.93,1.72,.56},{.77,.61,.79,1.98,1.61,.67}},
        {{.52,.42,-.26,.28,1.34,1.01},{.55,.06,-.04,.51,1.60,-.40},{.53,-.02,.33,.47,1.43,-.30}}
    };

    private static Vec3 point(Cast c,double[] sample,int i) {
        var f=c.forward;
        return c.player.position().add(f.scale(sample[i+1])).add(-f.z*sample[i],sample[i+2],f.x*sample[i]);
    }

    private static boolean intersects(Cast c,int cut) {
        var box=c.target.getBoundingBox().inflate(.32);
        var frames=CUTS[cut];
        for (int i=1;i<frames.length;i++) {
            Vec3 a=point(c,frames[i-1],0), b=point(c,frames[i-1],3);
            Vec3 u=point(c,frames[i],0), v=point(c,frames[i],3);
            for (int j=0;j<=6;j++) {
                var grip=a.lerp(u,j/6D);
                if (box.contains(grip) || box.clip(grip,b.lerp(v,j/6D)).isPresent()) return true;
            }
        }
        return false;
    }

    private static boolean strike(Cast c,int cut,float multiplier) {
        var p=c.player;
        var t=c.target;
        if (!p.hasLineOfSight(t) || p.isAlliedTo(t) || t.isSpectator()
                || t instanceof ServerPlayer other && !p.canHarmPlayer(other) || !intersects(c,cut)) return false;
        var source=p.damageSources().playerAttack(p);
        boolean repeat=c.last!=null && t.getLastDamageSource()==c.last;
        int old=t.invulnerableTime;
        if (repeat) t.invulnerableTime=0;
        try {
            if (!ScriptedAttackDamageHandler.hurt(()->t.hurt(source,c.damage*multiplier))) return false;
            c.last=source;
        } finally {
            if (repeat) t.invulnerableTime=Math.max(old,t.invulnerableTime);
        }
        c.level.playSound(null,p.blockPosition(),c.braver ? ModSoundsRM.CRITSLASH.get() : ModSoundsRM.SLASH.get(),
                SoundSource.PLAYERS,1F,1F);
        return true;
    }

    private static void cross(Cast c,int stage,float factor) {
        if (!strike(c,stage-1,factor)) return;
        if (c.mark==null) c.mark=CrossSlashEffectEntity.spawn(c.level,c.target,c.player);
        if (c.mark!=null) c.mark.setStage(stage);
    }

    private static void finish(Cast c) {
        ACTIVE.remove(c.player.getUUID());
        if (c.mark!=null) c.mark.discard();
        var lock=c.player.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (lock!=null && lock.getAmplifier()==LOCK) c.player.removeEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        Cast c=ACTIVE.get(event.getEntity().getUUID());
        if (c!=null) finish(c);
    }

    private static void spawnBraverSlashVfx(
            ServerLevel level,
            ServerPlayer player,
            LivingEntity target
    ) {
        double x =
                (player.getX() + target.getX()) * 0.5D;

        double y =
                target.getY()
                        + target.getBbHeight() * 1.25D;

        double z =
                (player.getZ() + target.getZ()) * 0.5D;

        // Main sword-swing streak
        level.sendParticles(
                ParticleTypes.SWEEP_ATTACK,
                x,
                y,
                z,
                2,
                0.15D,
                0.35D,
                0.15D,
                0.0D
        );

        // Small bright sparks around the descending blade
        level.sendParticles(
                ParticleTypes.CRIT,
                x,
                y,
                z,
                10,
                0.20D,
                0.40D,
                0.20D,
                0.08D
        );
    }

    private static void spawnBraverImpactVfx(
            ServerLevel level,
            LivingEntity target
    ) {
        double x = target.getX();
        double y = target.getY() + 0.15D;
        double z = target.getZ();

        // Bright impact flash
        level.sendParticles(
                ParticleTypes.FLASH,
                x,
                y + 0.5D,
                z,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        // Heavy hit burst
        level.sendParticles(
                ParticleTypes.CRIT,
                x,
                y + 0.5D,
                z,
                24,
                0.45D,
                0.35D,
                0.45D,
                0.18D
        );

        // Ground dust
        level.sendParticles(
                ParticleTypes.CLOUD,
                x,
                y,
                z,
                14,
                0.55D,
                0.08D,
                0.55D,
                0.08D
        );

        // Small shockwave ring
        int points = 16;
        double radius = 1.25D;

        for (int i = 0; i < points; i++) {
            double angle =
                    (Math.PI * 2.0D * i) / points;

            double px =
                    x + Math.cos(angle) * radius;

            double pz =
                    z + Math.sin(angle) * radius;

            level.sendParticles(
                    ParticleTypes.CLOUD,
                    px,
                    y + 0.05D,
                    pz,
                    1,
                    0.0D,
                    0.02D,
                    0.0D,
                    0.02D
            );
        }
    }
}