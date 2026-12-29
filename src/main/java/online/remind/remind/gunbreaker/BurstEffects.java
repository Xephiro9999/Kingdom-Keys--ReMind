package online.remind.remind.gunbreaker;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.lwjgl.opengl.GL30;
import java.util.HashMap;
import java.util.Map;
import static online.remind.remind.gunbreaker.BurstTiming.*;

@EventBusSubscriber(modid="kkremind",value=Dist.CLIENT)
public final class BurstEffects {
    private BurstEffects() {}
    private record Blade(int id, int start) {}
    private static final Map<Integer,Blade> blades=new HashMap<>();
    private static int clock;
    private static long holdUntil, hitAt;
    private static int force;
    private static boolean capture, directed;
    private static TextureTarget still;
    private static Vec3 axis;

    static void cue(BurstNetwork.Cue cue) {
        if (cue.kind()==0) {
            blades.put(cue.owner(),new Blade(cue.id(),clock-(cue.tick()-LION)));
        } else if(cue.kind()<0) {
            blades.computeIfPresent(cue.owner(),(k,b)->b.id()==cue.id()?null:b);
        } else {
            var state=BurstHud.status();
            if (state==null || state.id()!=cue.id()) return;
            force=cue.kind();
            hitAt=Util.getMillis();
            holdUntil=hitAt+(force==3?135:force==2?90:50);
            capture=true;
        }
    }

    static void clearLocal() {
        directed=false;
        force=0;
        capture=false;
        holdUntil=0;
        axis=null;
    }

    static void clear() {
        clearLocal();
        blades.clear();
        release();
    }

    private static void release() {
        if(still!=null) {
            still.destroyBuffers();
            still=null;
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null) { clear(); return; }
        if(!mc.isPaused()) clock++;
        blades.entrySet().removeIf(entry -> clock-entry.getValue().start()>END-LION+2
                || mc.level.getEntity(entry.getKey())==null);
        if(BurstHud.status()==null) {
            clearLocal();
            release();
        }
    }

    // Resolve the actual held stack, including a remote player's main hand.
    static float age(ItemStack stack) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null || blades.isEmpty()) return -1;
        for(var entry:blades.entrySet()) {
            if(mc.level.getEntity(entry.getKey()) instanceof Player p && p.getMainHandItem()==stack)
                return clock-entry.getValue().start()+mc.getTimer().getGameTimeDeltaPartialTick(false);
        }
        return -1;
    }

    // Hold only the world color attachment. GUI rendering and input continue at full speed.
    @SubscribeEvent
    public static void beforeGui(RenderGuiEvent.Pre event) {
        Minecraft mc=Minecraft.getInstance();
        if(Util.getMillis()>=holdUntil || mc.screen!=null || BurstHud.status()==null) return;
        RenderTarget main=mc.getMainRenderTarget();
        int w=main.width,h=main.height;
        if(w<=0 || h<=0 || main.frameBufferId<=0) return;
        int read=GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw=GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        if(draw!=main.frameBufferId) return;
        try {
            if(still==null || still.width!=w || still.height!=h) {
                release();
                still=new TextureTarget(w,h,false,Minecraft.ON_OSX);
                capture=true;
            }
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,capture?main.frameBufferId:still.frameBufferId);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,capture?still.frameBufferId:main.frameBufferId);
            GL30.glBlitFramebuffer(0,0,w,h,0,0,w,h,GL30.GL_COLOR_BUFFER_BIT,GL30.GL_NEAREST);
            capture=false;
        } finally {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,draw);
        }
    }

    public record Shot(Vec3 position,float yaw,float pitch,float roll) {}

    static float ease(float a,float b,float t) {
        float s=Mth.clamp((t-a)/(b-a),0F,1F);
        return s*s*(3-2*s);
    }

    public static Shot shot(Camera camera,Entity subject,float partial) {
        Minecraft mc=Minecraft.getInstance();
        if(camera!=mc.gameRenderer.getMainCamera()) return null;
        directed=false;
        var state=BurstHud.status();
        if(state==null || mc.player==null || subject!=mc.player || mc.level==null
                || mc.player.isSpectator() || mc.player.isSleeping() || !mc.player.isAlive()) return null;
        float t=BurstHud.time(partial);
        boolean lion=state.hits()==PERFECT && t>=LION;
        float end=state.hits()==PERFECT ? END : LION;
        float blend=ease(0,9,t)*(1-ease(end-9,end,t));
        if(blend<=0) return null;
        Entity victim=mc.level.getEntity(state.target());
        Vec3 feet=subject.getPosition(partial), eye=subject.getEyePosition(partial);
        if(victim!=null && t<LION+82) {
            Vec3 delta=victim.getPosition(partial).subtract(feet).multiply(1,0,1);
            if(delta.lengthSqr()>.05) axis=delta.normalize();
        }
        if(axis==null) return null;
        Vec3 side=axis.cross(new Vec3(0,1,0));
        float u=t-LION;
        float close=lion ? 1-ease(54,70,u) : ease(25,42,t)*(1-ease(57,75,t));
        float release=lion?ease(79,100,u):0;
        double arc=lion ? .86-.014*Math.min(u,74) : -.55+.008*t;
        double distance=3.65-1.48*close+1.35*release;
        Vec3 focus=feet.add(0,1.03+.36*close,0).add(axis.scale(.86-.48*close));
        double lift=lion ? .45-.78*close+release : .45+.46*Math.cos(t*.05);
        Vec3 desired=focus.add(side.scale(distance*Math.cos(arc)))
                .add(axis.scale(distance*Math.sin(arc))).add(0,lift,0);
        // Sweep a small near-plane box from the player's eyes to avoid going through walls.
        Vec3 ray=desired.subtract(eye);
        double limit=1;
        for(int i=0;i<8;i++) {
            Vec3 start=eye.add((i&1)==0?-.13:.13,(i&2)==0?-.13:.13,(i&4)==0?-.13:.13);
            var block=mc.level.clip(new ClipContext(start,start.add(ray),ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE,subject));
            if(block.getType()!=HitResult.Type.MISS)
                limit=Math.min(limit,(block.getLocation().distanceTo(start)-.16)/ray.length());
        }
        if(limit*ray.length()<1.05) return null;
        Vec3 pos=camera.getPosition().lerp(eye.add(ray.scale(limit)),blend);
        if(pos.distanceTo(eye)<.68) return null;
        Vec3 look=focus.subtract(pos);
        float yaw=(float)Math.toDegrees(Math.atan2(-look.x,look.z));
        float pitch=(float)-Math.toDegrees(Math.atan2(look.y,look.horizontalDistance()));
        float recoil=force==0 ? 0 : force*(1-ease(0,185,Util.getMillis()-hitAt));
        directed=true;
        return new Shot(pos,Mth.rotLerp(blend,camera.getYRot(),yaw),
                Mth.lerp(blend,camera.getXRot(),pitch)-recoil,
                blend*((float)Math.sin(t*.055)*2+recoil*1.4F));
    }

    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void hideHand(RenderHandEvent event) {
        if(directed && BurstHud.status()!=null) event.setCanceled(true);
    }
}
