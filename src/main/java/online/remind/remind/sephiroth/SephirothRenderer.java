package online.remind.remind.sephiroth;

import java.io.*;
import java.util.zip.GZIPInputStream;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3f;
import org.joml.Quaternionf;

@EventBusSubscriber(modid="kkremind",value=Dist.CLIENT)
public final class SephirothRenderer extends EntityRenderer<Sephiroth> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(SephirothContent.BOSS,SephirothRenderer::new);
        event.registerEntityRenderer(SephirothContent.ORB,ThrownItemRenderer::new);
    }
    private static final ResourceLocation[] SKINS={
        SephirothContent.id("sephiroth/0.png"),SephirothContent.id("sephiroth/1.png"),SephirothContent.id("sephiroth/2.png")
    };
    record Part(int skin,int[] indices,float[] uv,short[] positions,float[] scratch,byte[] grip){}
    private final Bank bank;
    static final class Bank {
        static final int SAMPLES=1043, SUB=16;
        final Part[] mesh=new Part[17];
        final Vector3f[] origin=new Vector3f[SAMPLES];
        final Quaternionf[] rotation=new Quaternionf[(SAMPLES-1)*SUB+1];
        final float[][] sword=new float[2][];
        private final Vector3f point=new Vector3f(),next=new Vector3f(),center=new Vector3f();
        private final Quaternionf orientation=new Quaternionf();
        private static float scalar(DataInputStream in) throws IOException {
            float f=in.readFloat();
            if(!Float.isFinite(f))throw new IOException("Invalid sword transform");
            return f;
        }
        Bank(DataInputStream in) throws IOException {
            if(in.readInt()!=1043||in.readInt()!=mesh.length)throw new IOException("Unexpected animation bank");
            for(int g=0;g<mesh.length;g++){
                int skin=in.readInt(),n=in.readInt(),faces=in.readInt();
                if(skin<0||skin>=3||n<1||n>8192||faces<1||faces>16384)throw new IOException("Invalid mesh group");
                int[] idx=new int[faces*3];float[] uv=new float[n*2];short[] xyz=new short[n*3*1043];
                for(int i=0;i<idx.length;i++){
                    idx[i]=in.readInt();
                    if(idx[i]<0||idx[i]>=n)throw new IOException("Invalid vertex");
                }
                for(int i=0;i<uv.length;i++)uv[i]=in.readFloat();
                for(int i=0;i<xyz.length;i++)xyz[i]=in.readShort();
                mesh[g]=new Part(skin,idx,uv,xyz,new float[n*3],new byte[2*n]);
            }

            if(in.readInt()!=0x4D534D32)throw new IOException("Missing MSM2 grip track");
            for(int i=0;i<SAMPLES;i++)origin[i]=new Vector3f(scalar(in),scalar(in),scalar(in));
            for(int i=0;i<rotation.length;i++){
                Quaternionf q=new Quaternionf(scalar(in),scalar(in),scalar(in),scalar(in));
                if(Math.abs(q.lengthSquared()-1)>.001f)throw new IOException("Invalid sword orientation");
                rotation[i]=q.normalize();
            }
            for(int g=0;g<2;g++){
                sword[g]=new float[mesh[g].scratch.length];
                for(int j=0;j<sword[g].length;j++)sword[g][j]=scalar(in);
            }
            for(Part p:mesh)in.readFully(p.grip);
            if(in.read()!=-1)throw new IOException("Unexpected trailing mesh data");
        }

        // Group 0 and 1 share a rigid pose. Hand vertices follow it in grip space.
        void sample(float time){
            int lo=(int)time,hi=Math.min(SAMPLES-1,lo+1);
            float f=time-lo;
            int slot=(int)(time*SUB);
            orientation.set(rotation[slot]).slerp(rotation[Math.min(slot+1,rotation.length-1)],time*SUB-slot).normalize();
            center.set(origin[lo]).lerp(origin[hi],f);
            boolean both=(lo>=91&&lo<=452)||(lo>=702&&lo<=783)||(lo>=991&&lo<=1005);
            for(int g=0;g<mesh.length;g++){
                Part p=mesh[g];
                float[] v=p.scratch;
                for(int i=0;i<v.length;i+=3){
                    if(g<2){
                        point.set(sword[g][i],sword[g][i+1],sword[g][i+2]).rotate(orientation).add(center);
                        v[i]=point.x;v[i+1]=point.y;v[i+2]=point.z;
                    }else{
                        int a=lo*v.length+i,b=hi*v.length+i;
                        for(int axis=0;axis<3;axis++){
                            int x=p.positions[a+axis],y=p.positions[b+axis];
                            v[i+axis]=(x+(y-x)*f)/2048f;
                        }
                        int w=2*(i/3);
                        int weight=(p.grip[w]&255)+(both?(p.grip[w+1]&255):0);
                        if(weight!=0 && f!=0){
                            local(p,a,lo,point);local(p,b,hi,next);
                            point.lerp(next,f).rotate(orientation).add(center);
                            float mix=Math.min(weight,255)/255f;
                            v[i]+=mix*(point.x-v[i]);v[i+1]+=mix*(point.y-v[i+1]);v[i+2]+=mix*(point.z-v[i+2]);
                        }
                    }
                    // The RTN waiting rig uses the opposite weapon arm. Combat already leads left.
                    if(lo<91)v[i]=-v[i];
                }
            }
        }
        private void local(Part p,int i,int frame,Vector3f out){
            short[] xyz=p.positions;
            out.set(xyz[i],xyz[i+1],xyz[i+2]).mul(1/2048f).sub(origin[frame]);
            rotation[frame*SUB].transformInverse(out);
        }
    }
    public SephirothRenderer(EntityRendererProvider.Context context){
        super(context);
        shadowRadius=.58f;
        try(var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(
                Minecraft.getInstance().getResourceManager().open(SephirothContent.id("sephiroth/body.bin.gz")))))){
            bank=new Bank(in);
        }catch(IOException ex){throw new UncheckedIOException("Unable to load Sephiroth",ex);}
    }
    @Override public ResourceLocation getTextureLocation(Sephiroth e){return SKINS[0];}
    // N_HB630 poses are sampled at 30 Hz. Only the waiting loop uses N_HB590_RTN.
    static float frame(Sephiroth e,float partial){
        float t=e.elapsed()+partial;
        float f=t*1.5f;
        if(e.deathTime>0)return 231+Math.min(25,(e.deathTime+partial)*1.5f);
        return switch(e.move()){
            case IDLE -> ((e.tickCount+partial)*1.5f)%90;
            case STALK -> e.stage()==3?210+f%20:156+e.stride(partial);
            case CUT -> 282+Math.min(74,f);
            case AIR -> 357+Math.min(30,f);
            case FOLLOW -> 388+Math.min(64,f);
            case FLASH -> 453+Math.min(94,f);
            case RUSH -> 991+Math.min(f,14);
            case SLIDE_END -> 257+Math.min(f,24);
            case RUN,ORBIT -> 193+f%16;
            case WARP,VANISH -> 91;
            case HOP -> 1006+Math.min(20,f);
            case LAND -> 1027+Math.min(15,f);
            case ANGEL -> 548+Math.min(120,f);
            case FLARE,LARGE -> 669+Math.min(32,f);
            case FIRE -> t<118?702+(f<26?f:18+(f-26)%8):729+Math.min(54,f-177);
            case METEOR -> t<287?784+(f<70?f:54+(f-70)%16):855+Math.min(10,f-430.5f);
            case PHASE -> 866+Math.min(124,f);
            case STUN -> t<17?231+Math.min(25,f):91+(f-25.5f)%64;
            case PARRY -> t<16?257+f:91+(f-24)%64;
            case OPEN,INTRO -> 91+f%64;
        };
    }
    @Override public void render(Sephiroth e,float yaw,float pt,PoseStack stack,MultiBufferSource buffers,int light){
        if(e.isAlive() && (e.move()==Sephiroth.Move.WARP||e.move()==Sephiroth.Move.VANISH))return;
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(-yaw));
        float time=frame(e,pt);
        bank.sample(time);
        int overlay=OverlayTexture.pack(0f,e.hurtTime>0);
        Vector3f normal=new Vector3f(),edge=new Vector3f();
        for(Part p:bank.mesh){
            VertexConsumer out=buffers.getBuffer(RenderType.entityCutoutNoCull(SKINS[p.skin]));
            float[] v=p.scratch;
            for(int i=0;i<p.indices.length;i+=3){
                int a=p.indices[i]*3,b=p.indices[i+1]*3,c=p.indices[i+2]*3;
                edge.set(v[c]-v[a],v[c+1]-v[a+1],v[c+2]-v[a+2]);
                normal.set(v[b]-v[a],v[b+1]-v[a+1],v[b+2]-v[a+2]).cross(edge);
                if(normal.lengthSquared()<1e-14f)continue;
                normal.normalize();
                if(time<91)normal.negate();
                for(int k=0;k<4;k++){
                    int j=p.indices[i+Math.min(k,2)];
                    out.addVertex(stack.last(),v[j*3],v[j*3+1],v[j*3+2]).setColor(255,255,255,255)
                       .setUv(p.uv[j*2],p.uv[j*2+1]).setOverlay(overlay).setLight(light)
                       .setNormal(stack.last(),normal.x,normal.y,normal.z);
                }
            }
        }
        stack.popPose();
        super.render(e,yaw,pt,stack,buffers,light);
    }
}