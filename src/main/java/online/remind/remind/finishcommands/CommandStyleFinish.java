package online.remind.remind.finishcommands;

import java.util.*;
import online.remind.remind.network.stc.SCDarkDive;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import online.kingdomkeys.kingdomkeys.ability.ModAbilities;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.effects.ModMobEffects;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.ability.ModAbilitiesRM;
import online.remind.remind.capabilities.ModDataRM;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.handler.ScriptedAttackDamageHandler;
import online.remind.remind.network.PacketHandlerRM;

@EventBusSubscriber(modid=KingdomKeysReMind.MODID)
public final class CommandStyleFinish {
    private CommandStyleFinish() {}
    private static final int LOCK = 12;
    private static final Map<UUID,Cast> ACTIVE = new HashMap<>();

    enum Style {
        EX_SOLDIER(87,40,50,60), // 705A sword plant, sustained pulses, recovery
        DARK_IMPULSE(67),
        FEVER_PITCH(94,38,43,48,53,68),
        CRITICAL_IMPACT(81,53),
        SPELLWEAVER(60),
        DIAMOND_DUST(40,30),
        THUNDER_BOLT(80,30,45,60),
        FIRESTORM(82,48,54,60);

        final int duration;
        final int[] frames;
        final String id = name().toLowerCase(Locale.ROOT);
        Style(int last,int... frames) {
            this.duration=BbsFinishCues.end(last);
            this.frames=frames;
        }
    }

    // Match the same saved choice and starting path used by Heat Slash and Gold Rush.
    public static String variant(net.minecraft.world.entity.player.Player player,String style) {
        var data=PlayerData.get(player);
        var global=ModDataRM.getGlobal(player);
        FinishStyle choice=global.getFinishStyle().resolve(data==null?null:data.getChosen());
        FinishStyle primary=switch(style) {
            case "firestorm" -> FinishStyle.TERRA;
            case "diamond_dust" -> FinishStyle.AQUA;
            case "thunder_bolt" -> FinishStyle.VENTUS;
            default -> choice;
        };
        return choice==primary?style:style+"_"+choice.name().toLowerCase(Locale.ROOT);
    }

    private static final class Cast {
        final String clip;
        final int duration;
        final int[] frames;
        final Style style;
        final String form;
        final ServerPlayer player;
        final net.minecraft.server.level.ServerLevel world;
        final float power;
        final Vec3 forward;
        final Map<UUID,net.minecraft.world.damagesource.DamageSource> hits=new HashMap<>();
        
        Vec3 origin;
        int age;
        boolean airborne, landed;
        Cast(ServerPlayer p, Style s, String form, PlayerData data) {
            player=p;
            world=p.serverLevel();
            style=s;
            clip=variant(p,s.id);
            duration=switch(clip) {
                case "firestorm_ventus" -> BbsFinishCues.end(79);
                case "firestorm_aqua" -> BbsFinishCues.end(81);
                case "diamond_dust_ventus" -> BbsFinishCues.end(39);
                case "thunder_bolt_aqua" -> BbsFinishCues.end(83);
                default -> s.duration;
            };
            frames=switch(clip) {
                case "firestorm_aqua" -> new int[]{52,58,64};
                case "diamond_dust_ventus" -> new int[]{29};
                default -> s.frames;
            };
            this.form=form;
            forward=FinishCombat.horizontal(p.getLookAngle());
            int boost=switch(s) {
                case DARK_IMPULSE -> data.getNumberOfAbilitiesEquipped(ModAbilitiesRM.DARKNESS_BOOST);
                case FIRESTORM -> data.getNumberOfAbilitiesEquipped(ModAbilities.FIRE_BOOST);
                case DIAMOND_DUST -> data.getNumberOfAbilitiesEquipped(ModAbilities.BLIZZARD_BOOST);
                case THUNDER_BOLT -> data.getNumberOfAbilitiesEquipped(ModAbilities.THUNDER_BOOST);
                case EX_SOLDIER, CRITICAL_IMPACT -> data.getNumberOfAbilitiesEquipped(ModAbilities.CRITICAL_BOOST);
                default -> 0;
            };
            power=(data.getMagic(true)+data.getStrength(true))*.5F*(1F+.25F*boost);
        }
    }

    public static boolean active(ServerPlayer p) { return ACTIVE.containsKey(p.getUUID()); }

    public static boolean handles(String form) {
        for (Style s:Style.values()) if (form.equals(KingdomKeysReMind.MODID+":form_"+s.id)) return true;
        return false;
    }

    public static void start(ServerPlayer p,String form) {
        var data=PlayerData.get(p);
        if (!handles(form) || active(p) || data==null || !p.isAlive() || p.isPassenger() || p.isSpectator()
                || p.hasEffect(ModMobEffectsRM.RM_ANIMATION_LOCK)
                || !ResourceLocation.parse(form).equals(data.getActiveDriveForm())) return;
        Style s=Style.valueOf(form.substring(form.indexOf(':')+6).toUpperCase(Locale.ROOT));
        var cast=new Cast(p,s,form,data);
        if (!p.addEffect(new MobEffectInstance(ModMobEffectsRM.RM_ANIMATION_LOCK,
                cast.duration+5,LOCK,false,false,false))) return;
        ACTIVE.put(p.getUUID(),cast);
        if (s==Style.DARK_IMPULSE) {
            cast.origin=p.position();
            SCDarkDive.send(p,cast.origin,0);
        }
        var global=ModDataRM.getGlobal(p);
        global.setStyleTicks((int) Math.max(global.getStyleTicks(),cast.duration+5));
        if (data.getFP()<3) data.setFP(3);
        PacketHandlerRM.syncGlobalToAllAround(p,global);
        if (KingdomKeysReMind.efmLoaded)
            online.remind.remind.integration.epicfight.init.CommandStyleAnimations.play(p,cast.clip);
        if (s==Style.EX_SOLDIER) {
            online.remind.remind.client.gui.FF7AttackHud.show(p,"Cherry Blossom");
            p.serverLevel().playSound(null,p.blockPosition(),online.remind.remind.client.sound.ModSoundsRM.LIMIT_BREAK.get(),SoundSource.PLAYERS,1F,1F);
        } else p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.BEACON_POWER_SELECT,SoundSource.PLAYERS,.55F,1.15F);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Cast c=ACTIVE.get(p.getUUID());
        if (c==null) return;
        var data=PlayerData.get(p);
        var lock=p.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if (c.player!=p || c.world!=p.serverLevel() || !p.isAlive() || p.isSpectator() || p.isPassenger()
                || lock==null || lock.getAmplifier()!=LOCK || data==null
                || !ResourceLocation.parse(c.form).equals(data.getActiveDriveForm())) {
            end(c);
            return;
        }
        if (data.getFP()<3) data.setFP(3);
        int t=++c.age;
        if (c.style==Style.DARK_IMPULSE) {
            darkImpulse(c,t);
        } else if (c.style==Style.CRITICAL_IMPACT) {
            if (t==2) velocity(c,.11,.68);
            if (t>2 && !p.onGround()) c.airborne=true;
            if (t>=10 && t<33 && !p.onGround()) velocity(c,0,0);
            if (t==33 && !p.onGround()) velocity(c,.08,-.98);
            if (t<=37) p.resetFallDistance();
            if (t>=33 && c.airborne && p.onGround() && !c.landed) {
                c.landed=true;
                strike(c,0);
            }
        } else if (c.style==Style.SPELLWEAVER) {
            if (t>=6 && t<34) {
                Vec3 dir=FinishCombat.horizontal(p.getLookAngle());
                p.setDeltaMovement(dir.x*.095,p.getDeltaMovement().y,dir.z*.095);
                p.hurtMarked=true;
                strike(c,t-6);
            }
        } else {
            if (c.style==Style.FEVER_PITCH && t==20) {
                int haste=data.getNumberOfAbilitiesEquipped(ModAbilitiesRM.ATTACK_HASTE);
                velocity(c,.45+.05*Math.min(2,haste),p.getDeltaMovement().y);
            }
            for (int i=0;i<c.frames.length;i++)
                if (t==BbsFinishCues.tick(c.frames[i])) strike(c,i);
        }
        if (c.style!=Style.DARK_IMPULSE && t%2==0) charge(c);
        if (t>=c.duration) end(c);
    }

    private static void velocity(Cast c,double speed,double vertical) {
        c.player.setDeltaMovement(c.forward.x*speed,vertical,c.forward.z*speed);
        c.player.hurtMarked=true;
    }

    private static void strike(Cast c,int index) {
        var p=c.player;
        var type=switch(c.style) {
            case EX_SOLDIER -> index==0 ? KKDamageTypes.LIGHTNING : index==1 ? KKDamageTypes.ICE : KKDamageTypes.FIRE;
            case FIRESTORM -> KKDamageTypes.FIRE;
            case DIAMOND_DUST -> KKDamageTypes.ICE;
            case THUNDER_BOLT -> KKDamageTypes.LIGHTNING;
            default -> KKDamageTypes.OFFHAND;
        };
        float damage=c.power*switch(c.style) {
            case FEVER_PITCH -> index==4?.40F:.15F;
            case FIRESTORM, THUNDER_BOLT -> 1F/3;
            case SPELLWEAVER -> 1F/28;
            default -> 1F;
        };
        for (LivingEntity target:c.world.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(6),
                e->FinishCombat.canHit(p,e,6))) {
            if (target instanceof net.minecraft.world.entity.player.Player other && !p.canHarmPlayer(other)) continue;
            var src=KKDamageTypes.getElementalDamage(type,p,p);
            var last=c.hits.get(target.getUUID());
            boolean repeat=last!=null && last==target.getLastDamageSource();
            int old=target.invulnerableTime;
            if (repeat) target.invulnerableTime=0;
            boolean applied;
            try {
                applied=ScriptedAttackDamageHandler.hurt(()->target.hurt(src,damage));
            } finally {
                if (repeat) target.invulnerableTime=Math.max(old,target.invulnerableTime);
            }
            if (!applied) continue;
            c.hits.put(target.getUUID(),src);
            if (c.style==Style.FIRESTORM) target.igniteForTicks(5);
            if (c.style==Style.DIAMOND_DUST) target.addEffect(new MobEffectInstance(ModMobEffects.FREEZE,80,0));
            if (c.style==Style.THUNDER_BOLT) bolt(c,target.position());
        }
        impact(c,index);
    }

    private static void bolt(Cast c,Vec3 pos) {
        Vec3 top=pos.add(0,4,0);
        for(int i=0;i<16;i++){
            Vec3 v=top.lerp(pos,i/16D);
            c.world.sendParticles(ParticleTypes.ELECTRIC_SPARK,v.x+.14*Math.sin(i*4),v.y,v.z,2,.06,.04,.06,.01);
        }
    }

    private static void charge(Cast c) {
        var fx=switch(c.style) {
            case EX_SOLDIER -> ParticleTypes.CHERRY_LEAVES;
            case FIRESTORM -> ParticleTypes.FLAME;
            case DIAMOND_DUST -> ParticleTypes.SNOWFLAKE;
            case THUNDER_BOLT -> ParticleTypes.ELECTRIC_SPARK;
            case CRITICAL_IMPACT -> ParticleTypes.CRIT;
            case SPELLWEAVER -> ParticleTypes.ENCHANT;
            default -> ParticleTypes.GLOW;
        };
        for(int i=0;i<3;i++){
            double a=c.age*.49+i*2.0944;
            double radius=c.style==Style.SPELLWEAVER?2:.8;
            Vec3 v=c.player.position().add(radius*Math.cos(a),.95+.65*Math.sin(a*2),radius*Math.sin(a));
            c.world.sendParticles(fx,v.x,v.y,v.z,3,.08,.08,.08,.01);
        }
    }

    private static void impact(Cast c,int index) {
        var p=c.player;
        var w=c.world;
        Vec3 v=p.position(), right=new Vec3(-c.forward.z,0,c.forward.x);
        var sound=switch(c.style) {
            case EX_SOLDIER -> index==0 ? SoundEvents.LIGHTNING_BOLT_IMPACT : index==1 ? SoundEvents.GLASS_BREAK : SoundEvents.GENERIC_EXPLODE.value();
            case FIRESTORM -> SoundEvents.BLAZE_SHOOT;
            case THUNDER_BOLT -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case DIAMOND_DUST -> SoundEvents.GLASS_BREAK;
            case SPELLWEAVER -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case CRITICAL_IMPACT -> SoundEvents.GENERIC_EXPLODE.value();
            default -> SoundEvents.PLAYER_ATTACK_SWEEP;
        };
        if(c.style!=Style.SPELLWEAVER || index%4==0)
            w.playSound(null,p.blockPosition(),sound,SoundSource.PLAYERS,.85F,1+index*.015F);
        switch(c.style) {
            case EX_SOLDIER -> {
                var spark=index==0 ? ParticleTypes.ELECTRIC_SPARK : index==1 ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME;
                for (int i=0;i<56;i++) {
                    double a=i*Math.PI/28, radius=4.8+.7*Math.cos(5*a);
                    w.sendParticles(spark,v.x+radius*Math.cos(a),v.y+.2,v.z+radius*Math.sin(a),2,.1,.22,.1,.045);
                }
                w.sendParticles(spark,v.x,v.y+1,v.z,36,1.4,.6,1.4,.13);
                w.sendParticles(ParticleTypes.CHERRY_LEAVES,v.x,v.y+2,v.z,18,1.65,.45,1.65,.04);
            }
            case FIRESTORM -> {
                Vec3 base=v.add(c.forward.scale(1.6)).add(right.scale((index-1)*1.65));
                for(int i=0;i<12;i++)
                    w.sendParticles(ParticleTypes.FLAME,base.x,base.y+.32*i,base.z,10,.34,.18,.34,.04);
                w.sendParticles(ParticleTypes.LAVA,base.x,base.y+.1,base.z,10,.4,.1,.4,.01);
            }
            case THUNDER_BOLT -> bolt(c,v.add(c.forward.scale(2)).add(right.scale(index-1)));
            case FEVER_PITCH -> {
                for(int i=0;i<(index==4?5:1);i++) {
                    Vec3 a=v.add(c.forward.scale(1.45)).add(right.scale((i-2)*(index==4?.55:0)));
                    w.sendParticles(ParticleTypes.SWEEP_ATTACK,a.x,a.y+1,a.z,1,0,0,0,0);
                    for(int j=-5;j<=5;j++){
                        Vec3 b=a.add(right.scale(j*.12));
                        w.sendParticles(ParticleTypes.GLOW,b.x,b.y+1+j*(index%2==0?.15:-.15),b.z,2,.04,.04,.04,.01);
                    }
                }
            }
            case SPELLWEAVER -> {
                double a=index*.7;
                w.sendParticles(ParticleTypes.END_ROD,v.x+2*Math.cos(a),v.y+1,v.z+2*Math.sin(a),5,.3,.3,.3,.04);
            }
            default -> {
                boolean ice=c.style==Style.DIAMOND_DUST;
                w.sendParticles(ice?ParticleTypes.SNOWFLAKE:ParticleTypes.EXPLOSION,v.x,v.y+.55,v.z,ice?140:4,.7,.55,.7,.12);
                for(int i=0;i<40;i++){
                    double a=i*Math.PI/20;
                    w.sendParticles(ice?ParticleTypes.ITEM_SNOWBALL:ParticleTypes.POOF,
                        v.x+3*Math.cos(a),v.y+.2,v.z+3*Math.sin(a),5,.14,.25,.14,.08);
                }
            }
        }
    }

    private static void end(Cast c) {
        var p=c.player;
        if(!ACTIVE.remove(p.getUUID(),c)) return;
        if(c.style==Style.DARK_IMPULSE && !p.isRemoved()) SCDarkDive.send(p,c.origin,-1);
        var lock=p.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        if(lock!=null && lock.getAmplifier()==LOCK) p.removeEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        var data=PlayerData.get(p);
        if(data==null || !ResourceLocation.parse(c.form).equals(data.getActiveDriveForm())) return;
        var global=ModDataRM.getGlobal(p);
        global.setStyleTicks(0);
        global.setSituationValue(0);
        global.setStyle("NONE");
        data.setFP(0);
        PacketHandlerRM.syncGlobalToAllAround(p,global);
        PacketHandler.sendTo(new SCSyncPlayerData(p),p);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        Cast c=ACTIVE.get(event.getEntity().getUUID());
        if(c!=null && c.player==event.getEntity()) end(c);
    }

    private static void darkImpulse(Cast c,int t) {
        var p=c.player;
        var w=c.world;
        if(t==4) w.playSound(null,p.blockPosition(),SoundEvents.ENDERMAN_TELEPORT,SoundSource.PLAYERS,.55F,.52F);
        if(t==11) {
            var target=w.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(12),
                    e->!(e instanceof net.minecraft.world.entity.player.Player) && FinishCombat.canHit(p,e,12)
                            && !e.isAlliedTo(p) && e.isAttackable())
                    .stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
            if (target!=null) {
                // Only the animated mesh sinks. Keep the player on a supported surface.
                var dest=target.position().subtract(c.forward.scale(.48));
                var box=p.getBoundingBox().move(dest.subtract(p.position()));
                if (w.getWorldBorder().isWithinBounds(box) && w.noCollision(p,box)
                        && !w.noCollision(p,box.move(0,-.15,0)) && !w.containsAnyLiquid(box)) {
                    p.teleportTo(dest.x,dest.y,dest.z);
                }
            }
            SCDarkDive.send(p,c.origin,t);
        }
        if (t==21) w.playSound(null,p.blockPosition(),SoundEvents.WARDEN_SONIC_BOOM,SoundSource.PLAYERS,.55F,1.3F);
        for(int frame=28;frame<=46;frame++) {
            if (BbsFinishCues.tick(frame)!=t) continue;
            var boxes=DarkHandBounds.at(true,frame,p.position(),Vec3.directionFromRotation(0,p.yBodyRot));
            Vec3 center=boxes[1].getCenter();
            if(frame>=32 && frame<=43) w.sendParticles(ParticleTypes.REVERSE_PORTAL,center.x,center.y,center.z,3,.17,.14,.17,.015);
            for (var e:w.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(4),
                    e->!c.hits.containsKey(e.getUUID()) && FinishCombat.canHit(p,e,5) && !p.isAlliedTo(e))) {
                if (e instanceof net.minecraft.world.entity.player.Player other && !p.canHarmPlayer(other)) continue;
                if (!DarkHandBounds.intersects(boxes,e.getBoundingBox())) continue;
                var source=KKDamageTypes.getElementalDamage(KKDamageTypes.DARKNESS,p,p);
                if (ScriptedAttackDamageHandler.hurt(()->e.hurt(source,c.power))) {
                    c.hits.put(e.getUUID(),source);
                    e.push(c.forward.x*.16,.72,c.forward.z*.16);
                    e.hurtMarked=true;
                }
            }
        }
    }
}
