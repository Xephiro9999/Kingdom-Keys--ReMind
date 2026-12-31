package online.remind.remind.integration.epicfight.init;

import java.io.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.driveform.ModDriveFormsRM;
import online.kingdomkeys.kingdomkeys.data.PlayerData;

@EventBusSubscriber(modid=KingdomKeysReMind.MODID,value=Dist.CLIENT)
public final class DarkHandRenderer {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID,"textures/effect/dark_hand.png");
    private record Motion(boolean rc,float frame) {}
    // 30 Hz Tool_R tip for the four blade attacks, with the same root correction as the clips.
    private static final double[][][] BLADE={
        {{1.3551,0.5869,-0.8471},{1.6275,0.8672,0.5002},{1.3625,1.5701,0.8723},{0.6014,2.5863,-0.5021},{-0.4391,1.835,-1.3486},{-0.0838,1.2572,-1.519},{0.7344,0.7978,-1.345},{1.2193,0.2811,0.9999},{0.7321,0.3415,1.8083},{0.2476,0.6464,2.2221},{-0.5516,1.2925,2.1566},{-0.9242,1.5224,1.9997},{-1.1932,1.6248,1.8468},{-1.345,1.6755,1.7256},{-1.3709,1.7055,1.6855},{-1.3798,1.7257,1.6645},{-1.3756,1.7383,1.6608},{-1.3619,1.7405,1.6712},{-1.3421,1.7306,1.6914},{-1.32,1.7124,1.7166},{-1.2997,1.689,1.7426},{-1.2853,1.6618,1.7655},{-1.2816,1.6319,1.7817},{-1.2932,1.6006,1.7875},{-1.2384,1.4925,1.8123},{-1.0678,1.2929,1.8632},{-0.8254,1.0923,1.8914},{-0.5984,0.9069,1.8123},{-0.3529,0.7128,1.6368},{-0.116,0.6346,1.4485},{0.3514,0.8977,1.3911},{1.1834,1.4782,1.027},{1.5297,1.6811,0.5027},{1.612,1.5612,0.1732},{1.6256,1.2248,-0.2177},{1.4933,0.7948,-0.6481}},
        {{1.253,0.9334,0.2508},{1.23,1.9283,0.116},{0.4338,2.7837,-0.1024},{-0.0198,2.9483,-0.2062},{-0.3871,2.9559,-0.1953},{-0.6995,2.8233,-0.1235},{-1.002,2.5292,-0.2322},{-0.6746,2.0552,-1.0827},{0.6384,1.5367,-1.2862},{1.9087,0.3667,0.6262},{-0.2025,0.7539,2.4467},{-1.2549,1.38,1.9397},{-1.4635,1.6439,1.5895},{-1.5205,1.7519,1.4584},{-1.5422,1.8555,1.353},{-1.5349,1.9188,1.317},{-1.5399,1.9283,1.3287},{-1.5453,1.9227,1.3569},{-1.5469,1.9054,1.4005},{-1.5406,1.8774,1.4611},{-1.5192,1.8372,1.5422},{-1.4685,1.7808,1.6512},{-1.2541,1.8439,1.7834},{-1.0153,2.1123,1.679},{-0.8066,2.2814,1.5174},{-0.529,2.237,1.5561},{-0.0194,2.1657,1.5473},{1.2384,1.7459,1.0943},{1.7192,1.3897,0.3713},{1.5188,1.2742,0.3637},{1.2964,1.1225,0.368},{1.1085,0.976,0.3462},{0.9885,0.875,0.3145},{0.9473,0.8388,0.3002}},
        {{1.5256,0.8732,-0.2132},{1.1015,2.0369,-0.7439},{-0.5784,2.6073,-0.8516},{-0.8972,2.4028,-0.2767},{-1.0299,2.2049,0.0974},{-1.1074,1.9715,0.477},{-1.1399,1.7725,0.8408},{-0.4082,1.6642,1.255},{1.4892,1.4323,0.9924},{1.8555,0.9884,-0.0138},{1.357,0.887,-0.9242},{0.2137,0.7878,-1.6248},{-0.0969,0.6836,-1.5391},{-0.3856,0.655,-1.4626},{-0.67,0.6792,-1.3907},{-0.9593,0.753,-1.3073},{-1.2461,0.8778,-1.1941},{-1.5093,1.0454,-1.0391},{-1.7435,1.2383,-0.8451},{-1.9454,1.4467,-0.6118},{-2.0914,1.6589,-0.3354},{-2.1604,1.8517,-0.0198},{-2.1395,1.9839,0.3383},{-2.0227,2.0234,0.7512},{-1.0479,1.8894,1.2954},{-0.1156,1.7751,1.4275},{0.9568,1.5963,1.4832},{1.5971,1.4177,0.6792},{1.4999,1.1469,0.21}},
        {{0.9328,0.8147,0.2838},{1.5828,1.262,-0.1224},{1.6556,1.7254,-1.2068},{1.0561,1.7881,-1.9445},{0.13,1.675,-2.1556},{-0.269,1.8067,-1.9339},{1.2977,2.4972,-1.1162},{1.2998,2.1469,1.4195},{-1.2969,-0.2932,1.881},{-1.8134,-0.2364,-0.5285},{-1.7879,0.6988,-0.9041},{-1.4548,1.6299,-0.7133},{-0.2045,1.9518,-0.16},{0.067,1.9008,-0.4826},{-0.0973,1.9613,-0.4755},{-0.0461,2.2047,-0.2463},{0.1313,2.2934,-0.528},{1.1478,1.3715,-1.1957},{1.7286,0.0205,-0.0724},{1.2845,-0.4563,1.1453},{-0.4459,1.0978,2.3567},{-1.2555,3.5851,0.9869},{-0.8803,3.7671,-1.3271},{0.4163,3.3723,-1.5447},{1.1786,2.5271,-1.1897},{1.2921,2.1432,-0.897},{1.2068,1.9679,-0.7157},{1.1142,1.9796,-0.6467},{1.4161,2.6958,-0.0379},{1.5181,2.3328,0.6766},{1.18,2.3649,0.5608},{0.901,2.3829,0.2131},{0.6322,2.3106,-0.2495},{0.3345,2.2104,-0.493},{0.3551,2.077,-0.7423},{0.2041,2.1144,-0.9374},{-1.4052,1.5723,-0.5323},{-1.5274,0.007,0.4179},{-1.1792,0.2772,0.8237},{-1.0126,0.6858,1.0593},{-0.4699,0.8858,1.4908},{0.6548,1.2582,1.6611},{1.3358,1.5542,1.2323},{1.4305,1.4708,0.842},{1.295,1.2017,0.5388},{1.0619,0.9322,0.3499}}
    };
    private static final int[] STRIKE={9,10,10,15};
    // getLocation() points at the JSON file. Match the registered clip ID instead.
    private static final class OptionalAnimation {
        static void trail(Player p,yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch<?> patch) {
            var ap=patch.getAnimator().getPlayerFor(null);
            if(ap==null || ap.getRealAnimation()==null)return;
            var clip=ap.getRealAnimation().get();
            if(clip==null || clip.getRegistryName()==null || !KingdomKeysReMind.MODID.equals(clip.getRegistryName().getNamespace()))return;
            String path=clip.getRegistryName().getPath();
            if(!path.startsWith("biped/command_style/dark_impulse_"))return;
            int index=path.charAt(path.length()-1)-'1';
            if(index<0 || index>=4)return;
            var points=BLADE[index];
            int first=Math.max(STRIKE[index]-5,(int)(ap.getPrevElapsedTime()*30)+1);
            int end=Math.min(STRIKE[index]+6,(int)(ap.getElapsedTime()*30));
            Vec3 forward=Vec3.directionFromRotation(0,p.yBodyRot);
            Vec3 right=new Vec3(-forward.z,0,forward.x);
            for(int i=first;i<=end;i++){
                double[] a=points[i-1],b=points[i];
                Vec3 u=p.position().add(right.scale(a[0])).add(0,a[1],0).add(forward.scale(a[2]));
                Vec3 v=p.position().add(right.scale(b[0])).add(0,b[1],0).add(forward.scale(b[2]));
                int count=Math.min(9,1+(int)(u.distanceTo(v)*6));
                for(int j=1;j<=count;j++){
                    Vec3 point=u.lerp(v,(double)j/count);
                    p.level().addParticle(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL,point.x,point.y,point.z,0,.04,0);
                    if(j%3==1) p.level().addParticle(net.minecraft.core.particles.ParticleTypes.SQUID_INK,point.x,point.y,point.z,0,.01,0);
                }
            }
        }

        static Vec3 wrist(Player p) {
            var patch=yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p,
                    yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch.class);
            if(patch==null) return null;
            trail(p,patch);
            if(!patch.isEpicFightMode())return null;
            var armature=patch.getArmature();
            var joint=armature.searchJointByName("Tool_L");
            if(joint==null) return null;
            var transform=armature.getBoundTransformFor(patch.getAnimator().getPose(1F),joint);
            Vec3 v=yesman.epicfight.api.utils.math.OpenMatrix4f.transform(patch.getModelMatrix(1F),
                    new Vec3(transform.m30,transform.m31,transform.m32));
            return p.position().add(-v.x,v.y,-v.z);
        }
        static Motion read(Player p,float delta) {
            var patch=yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p,
                    yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch.class);
            if(patch==null) return null;
            var player=patch.getAnimator().getPlayerFor(null);
            if(player==null || player.getRealAnimation()==null) return null;
            var anim=player.getRealAnimation().get();
            if(anim==null || anim.getRegistryName()==null || !KingdomKeysReMind.MODID.equals(anim.getRegistryName().getNamespace())) return null;
            String id=anim.getRegistryName().getPath();
            boolean rc=id.equals("biped/command_style/dark_impulse_finish");
            if(!rc && !id.equals("biped/command_style/dark_impulse_5")) return null;
            return new Motion(rc,30*Mth.lerp(delta,player.getPrevElapsedTime(),player.getElapsedTime()));
        }
    }

    private static final class Mesh {
        final float[] uv;
        final int[] indices;
        final short[][] frames;
        Mesh() {
            try(var in=new DataInputStream(new BufferedInputStream(Minecraft.getInstance().getResourceManager().open(
                    ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID,"dark_hand.bin"))))) {
                int vertices=in.readInt(),faces=in.readInt();
                if(vertices!=758 || faces!=458) throw new IOException("Unexpected Dark Impulse mesh");
                uv=new float[vertices*2]; indices=new int[faces*3]; frames=new short[119][vertices*3];
                for(int i=0;i<uv.length;i++) uv[i]=in.readFloat();
                for(int i=0;i<indices.length;i++) indices[i]=in.readUnsignedShort();
                for(var f:frames) for(int i=0;i<f.length;i++) f[i]=in.readShort();
            } catch(IOException ex) { throw new UncheckedIOException(ex); }
        }
        void render(VertexConsumer buffer,org.joml.Matrix4f m,Motion clip) {
            int frame=(int)clip.frame;
            int offset=clip.rc?51:0;
            short[] a=frames[offset+frame],b=frames[offset+frame+1];
            float d=clip.frame-frame;
            for(int j=0;j<indices.length;j+=3) for(int k=0;k<4;k++) {
                int v=indices[j+Math.min(k,2)],i=v*3;
                float x=Mth.lerp(d,(float)a[i],b[i])/4096F;
                float z=Mth.lerp(d,(float)a[i+1],b[i+1])/4096F;
                float y=Mth.lerp(d,(float)a[i+2],b[i+2])/4096F;
                buffer.addVertex(m,-x,y,z).setColor(255,255,255,255).setUv(uv[v*2],uv[v*2+1])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(0,1,0);
            }
        }
    }
    @SubscribeEvent
    public static void aura(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        var p=event.getEntity();
        if(!p.level().isClientSide || !p.isAlive() || p.isInvisible() || p.isSpectator()) return;
        var data=PlayerData.get(p);
        if(data==null || !data.isFormActive(ModDriveFormsRM.DARK_IMPULSE)) return;
        var dive=DIVES.get(p);
        if(dive!=null && p.tickCount-dive.start>=7 && p.tickCount-dive.start<=18) return;
        var v=KingdomKeysReMind.efmLoaded?OptionalAnimation.wrist(p):null;
        if(v==null) v=p.position().add(Vec3.directionFromRotation(0,p.yBodyRot-90).scale(.36)).add(0,.88,0);
        p.level().addParticle(net.minecraft.core.particles.ParticleTypes.SQUID_INK,v.x,v.y,v.z,0,.014,0);
        p.level().addParticle(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL,v.x,v.y,v.z,.05,.08,.05);
        if(p.tickCount%3==0) p.level().addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE,
                p.getRandomX(.65),p.getRandomY(),p.getRandomZ(.65),0,.035,0);
    }
    private record Dive(Vec3 origin,Vec3 exit,int start) {}
    private static final java.util.Map<Player,Dive> DIVES=new java.util.WeakHashMap<>();
    public static void sync(Player player,Vec3 origin,Vec3 exit,int tick) {
        if(tick<0) DIVES.remove(player);
        else DIVES.put(player,new Dive(origin,exit,player.tickCount-tick));
    }

    private static Motion motion(Player p,float partial) {
        Motion clip=KingdomKeysReMind.efmLoaded?OptionalAnimation.read(p,partial):null;
        if(clip!=null)return clip;
        var dive=DIVES.get(p);
        if(dive!=null && p.tickCount-dive.start<46)
            return new Motion(true,Math.max(0,p.tickCount-dive.start+partial)*1.5F);
        var lock=p.getEffect(ModMobEffectsRM.RM_ANIMATION_LOCK);
        return lock==null || lock.getAmplifier()!=12?null:new Motion(true,(51-lock.getDuration()+partial)*1.5F);
    }

    // Hide the held item and armor too, even when a renderer ignores negative root travel.
    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void submerged(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre event) {
        var p=event.getEntity();
        if(!DIVES.containsKey(p))return;
        var move=motion(p,event.getPartialTick());
        if(move!=null && move.rc && move.frame>=13 && move.frame<25)event.setCanceled(true);
    }

    private static void effects(Player p,Motion motion,Vec3 eye,com.mojang.blaze3d.vertex.PoseStack stack,
                                net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,float delta) {
        var pos=p.getPosition(delta);
        var dive=DIVES.get(p);
        Vec3 origin=motion.rc && dive!=null?dive.origin:pos;
        Vec3 exit=motion.rc && dive!=null?dive.exit:pos;
        Vec3 offset=origin.subtract(eye);
        stack.pushPose();
        stack.translate(offset.x,offset.y,offset.z);
        var matrix=stack.last().pose();
        var type=RenderType.debugQuads();
        var buffer=buffers.getBuffer(type);
        var fx=new DarkRift((x,y,z,color)->buffer.addVertex(matrix,(float)x,(float)y,(float)z).setColor(color),motion.frame);
        Vec3 travel=exit.subtract(origin);
        if(motion.rc)fx.draw(travel.x,travel.y,travel.z);
        if(motion.rc?motion.frame>=32 && motion.frame<57:motion.frame>=12 && motion.frame<33){
            Vec3 dir=Vec3.directionFromRotation(0,Mth.rotLerp(delta,p.yBodyRotO,p.yBodyRot));
            var palm=online.remind.remind.finishcommands.DarkHandBounds.at(motion.rc,(int)motion.frame,pos,dir)[1].getCenter().subtract(origin);
            fx.fist(palm.x,palm.y,palm.z,motion.rc);
        }
        stack.popPose();
        buffers.endBatch(type);
    }
    private static Mesh mesh;
    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null) return;
        float delta=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var eye=event.getCamera().getPosition();
        var stack=event.getPoseStack();
        var buffers=mc.renderBuffers().bufferSource();
        var type=RenderType.entityTranslucent(TEXTURE);
        boolean drew=false;
        for(var p:mc.level.players()){
            if(!p.isAlive() || p.isInvisibleTo(mc.player) || p.position().distanceToSqr(eye)>4096) continue;
            var data=PlayerData.get(p);
            if(data==null || !data.isFormActive(ModDriveFormsRM.DARK_IMPULSE)) continue;
            Motion motion=motion(p,delta);
            if(motion==null) continue;
            if(motion.rc || motion.frame>=12 && motion.frame<33) effects(p,motion,eye,stack,buffers,delta);
            if(motion.frame<(motion.rc?32:12) || motion.frame>=(motion.rc?59:33)) continue;
            if(mesh==null) mesh=new Mesh();
            Vec3 pos=p.getPosition(delta).subtract(eye);
            stack.pushPose();
            stack.translate(pos.x,pos.y,pos.z);
            stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-Mth.rotLerp(delta,p.yBodyRotO,p.yBodyRot)));
            mesh.render(buffers.getBuffer(type),stack.last().pose(),motion);
            stack.popPose();
            drew=true;
        }
        if(drew) buffers.endBatch(type);
    }
}
