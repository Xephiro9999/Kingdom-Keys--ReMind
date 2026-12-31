package online.remind.remind.sephiroth;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import online.kingdomkeys.kingdomkeys.client.sound.ModSounds;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;

public final class Sephiroth extends Monster {
    enum Move { IDLE, STALK, FLASH, CUT, AIR, FLARE, FIRE, ANGEL, RUSH, METEOR, STUN, OPEN, PHASE, FOLLOW, PARRY, RUN, ORBIT, WARP, HOP, LARGE, SLIDE_END, LAND, VANISH, INTRO }
    private static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(Sephiroth.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DUELIST=SynchedEntityData.defineId(Sephiroth.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DEATH_SEQUENCE =
            SynchedEntityData.defineId(Sephiroth.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VOICE =
            SynchedEntityData.defineId(Sephiroth.class, EntityDataSerializers.INT);
    enum Cue { NONE, MELEE, HURT, FLASH, FALL }
    private int nextGrunt;

    int voiceSignal() { return entityData.get(VOICE); }

    private void cue(Cue cue) {
        if (level().isClientSide || foe == null || isSilent()) return;
        if (cue == Cue.MELEE || cue == Cue.HURT) {
            if (tickCount < nextGrunt) return;
            nextGrunt = tickCount + (cue == Cue.HURT ? 13 : 9);
        }
        // A new counter lets consecutive hits trigger the same sound pool.
        entityData.set(VOICE, ((voiceSignal() & ~255) + 256) | cue.ordinal());
    }

    private final ServerBossEvent bar=new ServerBossEvent(Component.literal("Sephiroth"),BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.NOTCHED_10);
    private final List<Rock> rocks=new ArrayList<>();
    private record Rock(Vec3 impact,int due) {}
    private ServerPlayer foe;
    private Vec3 home, aim;
    private int connected,age,phase=1,airBudget,deadline,hidden,side,pressure,lastContact;
    private double flashStep;
    private boolean caught, sneaking;
    private final FightRules.Brain brain=new FightRules.Brain(()->random.nextDouble());
    private Move destination;
    private double circleAngle;
    private int generation;
    int generation(){return generation;}
    public Sephiroth(EntityType<? extends Sephiroth> type,Level level) {
        super(type,level);xpReward=250;setPersistenceRequired();
    }
    @Override public boolean isLeftHanded(){return true;}
    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,900).add(Attributes.ATTACK_DAMAGE,12)
                .add(Attributes.MOVEMENT_SPEED,.28).add(Attributes.FOLLOW_RANGE,48).add(Attributes.KNOCKBACK_RESISTANCE,.93);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);b.define(STATE,0);b.define(DUELIST,-1);
        b.define(DEATH_SEQUENCE,0);b.define(VOICE,0);
    }
    Move move(){return Move.values()[entityData.get(STATE)&255];}
    int audioState(){return entityData.get(STATE);}
    boolean dueling(Player player){return entityData.get(DUELIST)==player.getId() && isAlive() && player.isAlive();}
    int elapsed(){return Math.max(0,(((int)level().getGameTime()<<8)-entityData.get(STATE)+move().ordinal())>>8);}
    int stage(){return FightRules.phase(getHealth()/getMaxHealth());}
    boolean window(Player p){return entityData.get(DUELIST)==p.getId() && move()==Move.FLASH && FightRules.block(elapsed()) && isAlive();}
    boolean fighting(Player p){return foe==p && isAlive() && p.isAlive();}
    @Override public Component getName(){return hasCustomName()?getCustomName():Component.literal("Sephiroth");}
    @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource src){return false;}
    @Override protected InteractionResult mobInteract(Player p,InteractionHand hand){
        if(foe==null && p instanceof ServerPlayer sp && eligible(sp)) start(sp);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    private boolean eligible(ServerPlayer p){return p.isAlive()&&!p.isSpectator()&&!p.isCreative()&&!p.isRemoved()&&p.level()==level();}
    private void start(ServerPlayer p){
        foe=p;home=position();setTarget(p);entityData.set(DUELIST,p.getId());bar.addPlayer(p);
        phase=stage();hidden=pressure=0;generation++;brain.reset();face();enter(Move.INTRO);
    }
    private void command(boolean add){
        if(foe==null || foe.isRemoved() || foe.hasDisconnected())return;
        PlayerData d=PlayerData.get(foe);
        if(d!=null){
            if(add)d.addReactionCommand(SephirothContent.BLOCK,foe,10);else d.removeReactionCommand(SephirothContent.BLOCK);
            PacketHandler.sendTo(new SCSyncPlayerData(foe),foe);
        }
    }
    private void resetFight(){
        if(foe!=null && move()==Move.FLASH)command(false);
        entityData.set(VOICE,0);nextGrunt=0;
        brain.reset();generation++;bar.removeAllPlayers();bar.setDarkenScreen(false);rocks.clear();foe=null;setTarget(null);entityData.set(DUELIST,-1);
        setNoGravity(false);entityData.set(STATE,0);age=0;getNavigation().stop();
    }
    public void onBeaten() {
        if (level().isClientSide || !dead || entityData.get(DEATH_SEQUENCE) != 0) return;
        entityData.set(DEATH_SEQUENCE, 1);
        level().playSound(null, blockPosition(), ModSounds.bossKill.get(), SoundSource.HOSTILE, 1F, 1F);
        level().playSound(null, blockPosition(), SephirothContent.DEFEAT, SoundSource.HOSTILE, 1F, 1F);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && dead && entityData.get(DEATH_SEQUENCE) == 0) {
            onBeaten();
            resetFight();
        }
    }

    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return null; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) { return null; }
    @Override public void remove(RemovalReason reason){if(!level().isClientSide && foe!=null)resetFight();super.remove(reason);}
    @Override public boolean hurt(DamageSource src,float damage){
        if(src.is(DamageTypeTags.BYPASSES_INVULNERABILITY))return super.hurt(src,damage);
        if(!(src.getEntity() instanceof ServerPlayer sp)||!eligible(sp))return false;
        if(foe==null){start(sp);return false;}
        if(foe!=sp || move()==Move.INTRO || (move()==Move.FLASH && age<44) || move()==Move.PHASE || move()==Move.METEOR || move()==Move.VANISH || move()==Move.WARP)return false;
        boolean hit=super.hurt(src,damage);
        if(hit && isAlive()){
            if(stage()>phase){advancePhase();return true;}
            cue(Cue.HURT);
            // KH2 uses trap_damage_is_reaction. Approximate it with an interrupt,
            // a heavy melee hit, or sustained pressure within one combo.
            if(tickCount-lastContact>25)pressure=0;
            lastContact=tickCount;
            boolean interrupt=(move()==Move.ANGEL && age<64)||(move()==Move.AIR && age<8);
            boolean heavy=src.getDirectEntity()==sp && damage>=Math.max(12,sp.getAttributeValue(Attributes.ATTACK_DAMAGE)*1.4);
            if((move()!=Move.ANGEL || age<64) && (interrupt || heavy || ++pressure>=5)){
                pressure=0;
                brain.cancel();
                enter(Move.STUN);
            }
        }
        return hit;
    }
    private void face(){
        Vec3 d=foe.position().subtract(position());
        if(d.horizontalDistanceSqr()>.001){
            float yaw=(float)Math.toDegrees(Math.atan2(-d.x,d.z));setYRot(yaw);yBodyRot=yHeadRot=yaw;
        }
    }
    private void enter(Move next){
        if(move()==Move.FLASH && age>=7 && age<17)command(false);
        entityData.set(STATE,((int)level().getGameTime()<<8)|next.ordinal());
        age=0;connected=0;caught=false;sneaking=foe.isShiftKeyDown();getNavigation().stop();setDeltaMovement(Vec3.ZERO);
        setNoGravity(next==Move.FOLLOW||next==Move.ANGEL||next==Move.METEOR||next==Move.RUSH);
        bar.setDarkenScreen(next==Move.FLASH||next==Move.METEOR);
        aim=foe.position();
        switch(next){
            case INTRO -> message("Show me your strength...");
            case AIR -> airBudget=1+2*phase;
            case WARP,VANISH -> {
                getNavigation().stop();
                burst(ParticleTypes.REVERSE_PORTAL,position().add(0,1,0),35,.55);
            }
            case HOP -> {
                aim=direction().yRot((random.nextFloat()-.5f)*.698f);
                setDeltaMovement(0,.75,0);
            }
            case ANGEL -> {message("§dDescend… Heartless Angel!");}
            case METEOR -> {message("§6Meteor");playSound(SoundEvents.BLAZE_SHOOT,1,.5f);}
            case PHASE -> {message("§5All shall be one with me.");burst(ParticleTypes.PORTAL,position().add(0,1,0),80,.9);}
            case STUN,PARRY -> {playSound(SoundEvents.SHIELD_BLOCK,1,1);burst(ParticleTypes.CRIT,position().add(0,1,0),35,.6);}
            case FIRE -> playSound(SoundEvents.FIRECHARGE_USE,1,.65f);
            case STALK,RUN,ORBIT,RUSH -> {
                side=random.nextBoolean()?1:-1;
                deadline=FightRules.ticks(60+random.nextInt(31));
                if((next==Move.STALK||next==Move.RUN) && range()>=FightRules.NEAR)deadline*=2;
                aim=direction().yRot(side*1.570796f);
            }
            case FLARE,LARGE -> circleAngle=random.nextDouble()*Math.PI*2;
            case OPEN -> deadline=FightRules.ticks(45+random.nextInt(16));
            default -> {}
        }
    }
    void parry(ServerPlayer sp){
        if(!window(sp)||sp!=foe)return;brain.cancel();warpNear(2.5,false);enter(Move.PARRY);message("§aBlocked!");
    }
    private void message(String text){foe.displayClientMessage(Component.literal(text),true);}
    private void burst(ParticleOptions kind,Vec3 at,int n,double size){
        ((ServerLevel)level()).sendParticles(kind,at.x,at.y,at.z,n,size,size,size,.02);
    }
    private void warpNear(double radius,boolean behind){
        double a=Math.toRadians(foe.getYRot())+(behind?Math.PI:0);
        warpAround(radius,a);
    }
    private void warpAround(double radius,double a){
        for(double offset:new double[]{0,1.05,-1.05,Math.PI}){
            Vec3 pt=foe.position().add(-Math.sin(a+offset)*radius,2,Math.cos(a+offset)*radius);
            if(!level().hasChunkAt(BlockPos.containing(pt)) || !level().getWorldBorder().isWithinBounds(BlockPos.containing(pt)))continue;
            Vec3 old=position();
            if(randomTeleport(pt.x,pt.y,pt.z,false)){
                burst(ParticleTypes.REVERSE_PORTAL,old.add(0,1,0),25,.45);
                burst(ParticleTypes.PORTAL,position().add(0,1,0),25,.45);
                playSound(SoundEvents.ENDERMAN_TELEPORT,1,.8f);face();return;
            }
        }
    }
    private Vec3 direction(){return Vec3.directionFromRotation(0,getYRot());}
    private void moveBy(Vec3 d){move(MoverType.SELF,d);}
    private boolean hit(float factor){
        if(!fighting(foe)||!hasLineOfSight(foe))return false;
        int old=foe.invulnerableTime;
        if(old>0 && foe.getLastHurtByMob()==this)foe.invulnerableTime=0;
        boolean result=foe.hurt(damageSources().mobAttack(this),(float)getAttributeValue(Attributes.ATTACK_DAMAGE)*factor);
        if(!result)foe.invulnerableTime=Math.max(old,foe.invulnerableTime);
        return result;
    }
    private boolean cut(double reach,float power){
        Vec3 dir=direction(),d=foe.position().subtract(position());
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP,.9f,.9f+random.nextFloat()*.35f);
        for(int i=-5;i<=5;i++)burst(ParticleTypes.END_ROD,position().add(0,1.3,0).add(dir.yRot(i*.22f).scale(reach*.8)),1,0);
        if(Math.abs(d.y)>2.35 || d.horizontalDistance()>reach || dir.dot(d)<-.2)return false;
        if(foe.isBlocking() && foe.getLookAngle().dot(d)<0){playSound(SoundEvents.SHIELD_BLOCK,1,1);return false;}
        boolean landed = hit(power);
        if (landed) cue(Cue.MELEE);
        return landed;
    }
    private double range(){return foe.position().subtract(position()).horizontalDistance();}
    private void advancePhase(){
        phase=stage();pressure=0;brain.transition();
        if(phase==2){message("§5Know your place.");choose();}
        else begin(Move.PHASE);
    }
    private void choose(){begin(brain.next(phase,range()));}
    private void begin(Move m){
        if(m==Move.AIR||m==Move.FOLLOW||m==Move.ANGEL||m==Move.PHASE||m==Move.METEOR){
            destination=m;enter(Move.VANISH);
        }else enter(m);
    }
    private void relocate(){
        Move m=move()==Move.WARP?null:destination;
        double units=400+random.nextDouble()*1400;
        if(m==Move.AIR||m==Move.FOLLOW)units=200+random.nextDouble()*100;
        if(m==Move.ANGEL)units=1000+random.nextDouble()*500;
        warpAround(units*FightRules.UNIT,random.nextDouble()*2*Math.PI);
        if(m==null)choose();
        else {
            if(m==Move.FOLLOW)moveBy(new Vec3(0,Math.clamp(foe.getY()-getY(),0,8),0));
            enter(m);
        }
    }
    private void footwork(){
        double r=range();
        if(move()==Move.RUSH){
            moveBy(direction().yRot(side*1.047198f).scale(.82));
            if(age>=deadline||range()<FightRules.NEAR)enter(Move.SLIDE_END);
        }else if(move()==Move.ORBIT){
            moveBy(aim.yRot(side*age*.031416f).scale(.405));
            if(age>=deadline)choose();
        }else if(r<=FightRules.NEAR||age>=deadline)choose();
        else if(age%4==1)getNavigation().moveTo(foe,move()==Move.RUN?1.48:.56);
    }
    // N_HB630 walk advances 180 units over 36 samples.
    private float walkFrames, previousFrames;
    float stride(float partial){return (previousFrames+(walkFrames-previousFrames)*partial)%36;}
    @Override public void tick(){
        double startX=getX(),startZ=getZ();
        super.tick();
        if(level().isClientSide){
            walkFrames%=36;
            previousFrames=walkFrames;
            if(move()==Move.STALK && stage()!=3){
                double distance=Math.hypot(getX()-startX,getZ()-startZ);
                walkFrames+=(float)(Math.min(.35,distance)*36/(180*.0105));
            }else previousFrames=walkFrames=0;
        }
        if(level().isClientSide || !isAlive())return;
        if(foe==null){if(isNoGravity())setNoGravity(false);return;}
        if(!eligible(foe)||distanceToSqr(foe)>48*48 || home.distanceToSqr(foe.position())>52*52 || hidden>120){
            resetFight();setHealth(getMaxHealth());return;
        }
        hidden=hasLineOfSight(foe)?0:hidden+1;
        bar.setProgress(getHealth()/getMaxHealth());
        bar.setName(Component.literal("Sephiroth   •   "+phase));
        if(stage()>phase){advancePhase();return;}
        age++;
        if(phase==3 && tickCount%2==0)burst(ParticleTypes.PORTAL,position().add(0,1,0),5,.55);
        if(move()!=Move.FLASH || age<=14)face();
        switch(move()){
            case INTRO -> {if(age>=FightRules.ticks(220))enter(Move.FLASH);}
            case PHASE -> {if(age>=83)choose();}
            case STALK,RUN,ORBIT,RUSH -> footwork();
            case VANISH,WARP -> {if(age>=7)relocate();}
            case SLIDE_END -> {
                moveBy(direction().scale(Math.max(0,20-6*(age-1))*3*FightRules.UNIT));
                // OBJ_ATTACK 1221 on motion 162 replaces the plan with a spin slash and warp.
                if(age<=6 && range()<4 && cut(4,.5f)){
                    brain.cancel();brain.add(Move.WARP);enter(Move.CUT);
                }else if(age>=16)choose();
            }
            case HOP -> {
                moveBy(aim.scale(.28));
                if((age>2 && onGround())||age>=24)enter(Move.LAND);
            }
            case LAND -> {if(age>=10)choose();}
            case OPEN -> {if(age>=deadline)choose();}
            case STUN -> {
                if(age>=17){brain.revenge(phase,range());choose();}
            }
            case PARRY -> {if(age>=36)choose();}
            case FLASH -> flash();
            case CUT -> {
                double forward=FightRules.advance(age,phase);
                moveBy(direction().scale(Math.min(forward,Math.max(0,range()-1.65))));
                strikes(false);
                if(age>=50)choose();
            }
            case AIR -> {
                if(!caught && age>=8 && age<=10 && cut(4,.28f)){
                    caught=true;foe.push(0,.95,0);foe.hurtMarked=true;setNoGravity(true);
                }
                if(caught && age>=17 && airborne())begin(Move.FOLLOW);
                else if(age>=20)enter(Move.WARP);
            }
            case FOLLOW -> {
                moveBy(new Vec3(0,Math.clamp(foe.getY()-getY(),-.6,.8),0));
                strikes(true);
                if(age>=36 && !airborne())enter(Move.WARP);
                else if(age>=43){
                    if(--airBudget>0 && airborne())begin(Move.FOLLOW);
                    else enter(Move.WARP);
                }
            }
            case ANGEL -> angel();
            case FLARE,LARGE -> {
                int count=move()==Move.LARGE?10:3;
                int first=9;
                if(age>=first){
                    for(int i=0;i<count;i++){
                        int start=first+FightRules.ticks(i*2);
                        if(age==start)ShadowFlare.spawn(this,foe,circleAngle+2*Math.PI*i/count,
                            first+FightRules.ticks((count-1)*2+(count==10?420:120))-start);
                    }
                }
                if(age>=22)choose();
            }
            case FIRE -> fire();
            case METEOR -> meteor();
            default -> {}
        }
    }

    private boolean airborne(){return !foe.onGround() && foe.getHealth()>1;}
    private void strikes(boolean aerial){
        for(int i=0;i<(aerial?4:7);i++){
            if(!FightRules.active(aerial,i,age) || (connected & (1<<i))!=0)continue;
            if(cut(aerial?4:3.8+.3*phase,aerial?.43f:.36f)){
                connected|=1<<i;
                if(aerial && i<3){foe.setDeltaMovement(0,.32,0);foe.hurtMarked=true;}
            }
        }
    }
    private void flash(){
        if(age<=16){
            if(age==7){command(true);message("§a△ Block!");}
            if(!sneaking && foe.isShiftKeyDown() && window(foe)){parry(foe);return;}
            sneaking=foe.isShiftKeyDown();
            if(age<=14){
                aim=direction();
                flashStep=(10.5+Math.max(0,range()-600*FightRules.UNIT))/3;
            }
            if(age%3==0)burst(ParticleTypes.END_ROD,position().add(0,1.6,0),6,.22);

            return;
        }
        if(age<=19){
            if(age==17)command(false);
            if(age==17)playSound(SoundEvents.TRIDENT_THUNDER.value(),1,1.6f);
            Vec3 start=position();moveBy(aim.scale(flashStep));Vec3 end=position();
            for(int j=0;j<8;j++)burst(ParticleTypes.END_ROD,start.lerp(end,j/8d).add(0,1,0),2,.16);
            if(!caught && FightRules.nearSegment(start.x,start.z,end.x,end.z,foe.getX(),foe.getZ(),1.65)
                    &&Math.abs(foe.getY()-getY())<2.5) {
                caught=hit(.75f);
                if(caught)cue(Cue.FLASH);
            }
        }else if(age<=32 && caught){
            burst(ParticleTypes.CRIT,foe.position().add(0,1,0),6,.5);
            hit(.11f);
        }
        if(age==44)bar.setDarkenScreen(false);
        if(age>=63)choose();
    }
    private void angel(){
        if(age<13)moveBy(new Vec3(0,.20,0));
        Vec3 point=age<64?position().add(0,2.6,0):foe.position().add(0,2.5,0);
        for(int j=0;j<12;j++)burst(ParticleTypes.END_ROD,point.add(.54*Math.cos(j*.524),0,.54*Math.sin(j*.524)),1,0);
        if(age==64)playSound(SoundEvents.BEACON_ACTIVATE,1,1.5f);
        if(age>=84){
            if(hasLineOfSight(foe)&&!foe.getAbilities().invulnerable){
                foe.setHealth(Math.min(1,foe.getHealth()));
                PlayerData d=PlayerData.get(foe);
                if(d!=null){d.setMP(0);d.setRecharge(true);PacketHandler.sendTo(new SCSyncPlayerData(foe),foe);}
            }
            choose();
        }
    }
    private void fire(){
        if(age>=18 && age<138 && distanceTo(foe)<21 && hasLineOfSight(foe)){
            Vec3 d=position().subtract(foe.position()).multiply(1,0,1);
            if(d.length()>1){foe.push(d.normalize().scale(.085));foe.hurtMarked=true;}
        }
        if(FightRules.wave(age,18,20,15)>=0){
            double a=Math.toRadians(15+random.nextDouble()*330)-Math.toRadians(getYRot())+Math.PI/2;
            double r=(250+250*random.nextDouble())*FightRules.UNIT;
            Vec3 p=position().add(r*Math.cos(a),0,r*Math.sin(a));
            playSound(SoundEvents.BLAZE_SHOOT,.6f,1.2f);
            for(int j=0;j<8;j++)burst(ParticleTypes.FLAME,p.add(0,j*.54,0),9,.29);
            if(foe.position().subtract(p).horizontalDistance()<1.65 && Math.abs(foe.getY()-p.y)<4)hit(.55f);
        }
        if(age>=154)choose();
    }
    private void meteor(){
        if(age<17)moveBy(new Vec3(0,.32,0));
        if(age==31)cue(Cue.FALL);
        if(FightRules.wave(age,31,10,60)>=0){
            double r=age%2==0?0:2.7;
            rocks.add(new Rock(foe.position().add(Math.sin(age)*r,0,Math.cos(age)*r),age+15));
        }
        for(Rock rock:rocks){
            int t=rock.due()-age;
            Vec3 ground=rock.impact();
            burst(ParticleTypes.FLAME,ground.add(0,t*.77,0),8,.33);
            burst(ParticleTypes.SMOKE,ground.add(0,t*.77+.45,0),4,.23);
            if(t%3==0)for(int j=0;j<10;j++)burst(ParticleTypes.FLAME,ground.add(1.55*Math.cos(j*.628),.12,1.55*Math.sin(j*.628)),1,0);
            if(t==0){
                burst(ParticleTypes.EXPLOSION,ground,1,0);
                if(ground.distanceToSqr(foe.position())<3.25)hit(.38f);
            }
        }
        rocks.removeIf(r->r.due()<=age);
        if(age>=294)enter(Move.WARP);
    }
}
