package online.remind.remind.sephiroth;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public final class ShadowFlare extends ThrowableItemProjectile {
    private Sephiroth caster;
    private ServerPlayer duel;
    private boolean returned;
    private int delay, generation;
    private Vec3 offset;
    public ShadowFlare(EntityType<? extends ShadowFlare> type,Level level){
        super(type,level);setNoGravity(true);
    }
    @Override protected Item getDefaultItem(){return Items.ENDER_PEARL;}
    @Override public boolean isPickable(){return true;}
    static void spawn(Sephiroth s,ServerPlayer p,double a,int delay){
        double r=(200+s.getRandom().nextDouble()*100)*FightRules.UNIT;
        ShadowFlare ball=new ShadowFlare(SephirothContent.ORB,s.level());
        ball.caster=s;ball.duel=p;ball.setOwner(s);
        ball.delay=delay;ball.generation=s.generation();
        ball.offset=new Vec3(r*Math.cos(a),.65+s.getRandom().nextDouble()*1.575,r*Math.sin(a));
        ball.setPos(p.position().add(ball.offset));
        s.level().addFreshEntity(ball);
    }
    @Override public boolean hurt(DamageSource src,float damage){
        if(duel==null || src.getEntity()!=duel||returned)return false;
        returned=true;setOwner(duel);setDeltaMovement(caster.getEyePosition().subtract(position()).normalize().scale(.85));hurtMarked=true;
        return true;
    }
    @Override protected boolean canHitEntity(Entity e){
        return e!=null && (returned?e==caster:e==duel);
    }
    @Override protected void onHitEntity(EntityHitResult hit){
        if(level().isClientSide)return;
        if(returned)caster.hurt(damageSources().playerAttack(duel),12);
        else duel.hurt(damageSources().indirectMagic(this,caster),6);
        discard();
    }
    @Override protected void onHitBlock(BlockHitResult hit){if(!level().isClientSide)discard();}
    @Override public void tick(){
        if(!level().isClientSide){
            if(caster==null||duel==null||!caster.fighting(duel)||generation!=caster.generation()||tickCount>delay+60){discard();return;}
            if(!returned && tickCount<delay){
                Vec3 delta=duel.position().add(offset).subtract(position());
                setDeltaMovement(delta.scale(Math.min(.35,.65/Math.max(.001,delta.length()))));
                hurtMarked=true;
            }
            if(returned || tickCount==delay){
                LivingEntity target=returned?caster:duel;
                setDeltaMovement(target.getEyePosition().subtract(position()).normalize().scale(returned?.85:.48));
                hurtMarked=true;
            }
        }else for(int j=0;j<4;j++)level().addParticle(ParticleTypes.PORTAL,getX(),getY()+.3,getZ(),random.nextGaussian()*.22,random.nextGaussian()*.22,random.nextGaussian()*.22);
        super.tick();
    }
}