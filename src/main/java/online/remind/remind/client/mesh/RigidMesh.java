package online.remind.remind.client.mesh;

import java.io.*;

// RMS v1. One joint per vertex. Reused on the render thread, no per-frame allocations.
public final class RigidMesh {
    public static final class Part {
        public final int[] index, joint;
        public final float[] bind, posed;
        Part(DataInputStream in) throws IOException {
            int n=count(in,65536), size=count(in,196608);
            if (size%3!=0) throw new IOException("Incomplete triangles");
            joint=ints(in,n);
            bind=floats(in,n*8);
            posed=new float[n*6];
            index=ints(in,size);
            for(int v:index) if(v<0 || v>=n) throw new IOException("Bad vertex");
        }
    }
    public final Part[] parts;
    public final int frames;
    private final int[] parent;
    private final float[] keys;
    private final float[][] global;
    private final float[] local=new float[12];

    private static int count(DataInputStream in,int max) throws IOException {
        int n=in.readInt();
        if(n<1 || n>max) throw new IOException("Invalid mesh size");
        return n;
    }
    private static int[] ints(DataInputStream in,int n) throws IOException {
        int[] a=new int[n];
        for(int i=0;i<n;i++) a[i]=in.readInt();
        return a;
    }
    private static float[] floats(DataInputStream in,int n) throws IOException {
        float[] a=new float[n];
        for(int i=0;i<n;i++) a[i]=in.readFloat();
        return a;
    }
    public RigidMesh(InputStream stream) throws IOException {
        try(var in=new DataInputStream(new BufferedInputStream(stream))) {
            if(in.readInt()!=0x524d5301) throw new IOException("Expected RMS v1");
            int bones=count(in,256);
            frames=count(in,4096);
            parts=new Part[count(in,32)];
            parent=ints(in,bones);
            for(int i=0;i<bones;i++) if(parent[i]<-1 || parent[i]>=i) throw new IOException("Bad hierarchy");
            keys=floats(in,frames*bones*7);
            global=new float[bones][12];
            for(int i=0;i<parts.length;i++) {
                parts[i]=new Part(in);
                for(int b:parts[i].joint) if(b<0 || b>=bones) throw new IOException("Bad joint");
            }
            if(in.read()!=-1) throw new IOException("Unexpected mesh data");
        }
    }
    // Normalized shortest-path quaternion interpolation followed by parent composition.
    private void bone(int i,int a,int b,float t) {
        float[] k=keys, l=local, g=global[i];
        float u=1-t;
        float dot=0;
        for(int j=3;j<7;j++) dot+=k[a+j]*k[b+j];
        float v=dot<0?-t:t;
        float x=u*k[a+3]+v*k[b+3], y=u*k[a+4]+v*k[b+4];
        float z=u*k[a+5]+v*k[b+5], w=u*k[a+6]+v*k[b+6];
        float s=2/(x*x+y*y+z*z+w*w);
        l[0]=1-s*(y*y+z*z); l[1]=s*(x*y-w*z); l[2]=s*(x*z+w*y);
        l[4]=s*(x*y+w*z); l[5]=1-s*(x*x+z*z); l[6]=s*(y*z-w*x);
        l[8]=s*(x*z-w*y); l[9]=s*(y*z+w*x); l[10]=1-s*(x*x+y*y);
        for(int j=0;j<3;j++) l[4*j+3]=u*k[a+j]+t*k[b+j];
        if(parent[i]<0) { System.arraycopy(l,0,g,0,12); return; }
        float[] p=global[parent[i]];
        for(int r=0;r<12;r+=4) {
            for(int j=0;j<4;j++) g[r+j]=p[r]*l[j]+p[r+1]*l[j+4]+p[r+2]*l[j+8];
            g[r+3]+=p[r+3];
        }
    }
    // Optional model-specific offsets applied in model axes, before child composition.
    public interface Adjustment { void apply(int joint,float[] global); }
    public static void pitch(float[] m,float radians) {
        float c=(float)Math.cos(radians),s=(float)Math.sin(radians);
        for(int i=0;i<3;i++) {
            float y=m[i+4],z=m[i+8];
            m[i+4]=c*y-s*z;
            m[i+8]=s*y+c*z;
        }
    }
    public void pose(float frame) { pose(frame,null); }
    public void pose(float frame,Adjustment adjust) {
        frame=Math.max(0,Math.min(frames-1,frame));
        int a=(int)frame,b=Math.min(a+1,frames-1),n=parent.length;
        for(int i=0;i<n;i++) {
            bone(i,(a*n+i)*7,(b*n+i)*7,frame-a);
            if(adjust!=null) adjust.apply(i,global[i]);
        }
        for(Part p:parts) {
            float[] src=p.bind,dst=p.posed;
            for(int i=0;i<p.joint.length;i++) {
                float[] m=global[p.joint[i]];
                int k=8*i,j=6*i;
                for(int r=0;r<3;r++) {
                    int o=4*r;
                    dst[j+r]=m[o]*src[k]+m[o+1]*src[k+1]+m[o+2]*src[k+2]+m[o+3];
                    dst[j+r+3]=m[o]*src[k+3]+m[o+1]*src[k+4]+m[o+2]*src[k+5];
                }
            }
        }
    }
}
