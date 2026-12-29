package online.remind.remind.gunbreaker;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import online.remind.remind.reactioncommands.TriggerRC;
import org.joml.Matrix4f;

public final class LionBlade {
    private LionBlade() {}

    public static void draw(ItemStack stack,PoseStack pose,MultiBufferSource buffers) {
        float t=BurstEffects.age(stack);
        if(t<0 || t>=102 || !TriggerRC.isGunblade(stack)) return;
        float growth=BurstEffects.ease(12,26,t);
        float power=(.14F+.86F*growth)*(1-BurstEffects.ease(84,102,t));
        float length=switch(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()) {
            case "revolver","shear_trigger" -> 1.9F;
            case "twin_lance","punishment" -> 2.27F;
            default -> 2.25F;
        };
        float tip=length+growth*(.86F+.12F*Mth.sin(t*.36F));
        VertexConsumer sink=buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix=pose.last().pose();
        // Crossed, tapered strips keep the blade visible edge-on through the slash.
        for(int plane=0;plane<3;plane++) {
            float angle=plane*Mth.PI/3;
            float y=Mth.cos(angle), z=Mth.sin(angle);
            strip(sink,matrix,tip,y,z,.085F,195,248,255,Math.round(power*225));
            strip(sink,matrix,tip+.05F,y,z,.21F,26,159,255,Math.round(power*132));
            strip(sink,matrix,tip+.15F,y,z,.35F+.035F*Mth.sin(t),13,49,255,Math.round(power*68));
        }
        for(int j=0;j<5;j++) {
            float theta=t*.39F+j*2.4F;
            float start=-.76F+(tip+.35F)*((t*.061F+j*.2F)%1);
            float yy=Mth.cos(theta)*.23F,zz=Mth.sin(theta)*.23F;
            int alpha=Math.round(power*186);
            vertex(sink,matrix,start,yy,zz,84,203,255,alpha);
            vertex(sink,matrix,start+.4F,yy+.025F,zz,84,203,255,alpha);
            vertex(sink,matrix,start+.57F,yy,zz,84,203,255,0);
            vertex(sink,matrix,start+.4F,yy-.025F,zz,84,203,255,alpha);
        }
    }

    private static void strip(VertexConsumer v,Matrix4f m,float tip,float y,float z,float w,
                              int r,int g,int b,int a) {
        float x0=-.85F, w0=.06F;
        for(int i=1;i<=4;i++) {
            float x=i==1?-.43F:i==2?tip*.59F:i==3?tip*.85F:tip;
            float width=i==4?0:i==3?w*.66F:w;
            vertex(v,m,x0,y*w0,z*w0,r,g,b,i==1?0:a);
            vertex(v,m,x,y*width,z*width,r,g,b,a);
            vertex(v,m,x,-y*width,-z*width,r,g,b,a);
            vertex(v,m,x0,-y*w0,-z*w0,r,g,b,i==1?0:a);
            x0=x;
            w0=width;
        }
    }

    private static void vertex(VertexConsumer v,Matrix4f m,float x,float y,float z,int r,int g,int b,int a) {
        v.addVertex(m,x,y-.11F-.044F*x,z).setColor(r,g,b,a);
    }
}
