package online.remind.remind.integration.epicfight.init;

import static java.lang.Math.*;

/** Ground-space geometry in blocks. Clock is Terra's 30 fps source frame. */
final class DarkRift {
    interface Sink { void vertex(double x,double y,double z,int argb); }
    private static final int BLACK=0x090416, INK=0x200b45, VIOLET=0x6321cb,
        PINK=0xcd42fa, HOT=0xff92ed, LIGHT=0xffeaff;
    private static final double TAU=PI*2;
    private final Sink sink;
    private final double f;
    private double x,y,z;
    DarkRift(Sink sink,double frame) { this.sink=sink; f=frame; }
    private static double sat(double v){return min(1,max(0,v));}
    private static double ease(double v){v=sat(v);return v*v*(3-2*v);}
    private static int tint(int c,double a){return c|((int)(255*sat(a))<<24);}
    private void at(double x,double y,double z){this.x=x;this.y=y;this.z=z;}
    private void point(double angle,double radius,double height,int color){
        sink.vertex(x+cos(angle)*radius,y+height,z+sin(angle)*radius,color);
    }
    private void band(double r,double thickness,double h,double wave,double turn,
                      double arc,int inner,int outer,int steps){
        for(int i=0;i<steps;i++){
            double a=turn+arc*i/steps,b=turn+arc*(i+1)/steps;
            double u=r+wave*(sin(5*a+f*.16)+.45*sin(11*a-f*.19));
            double v=r+wave*(sin(5*b+f*.16)+.45*sin(11*b-f*.19));
            point(a,max(0,u-thickness),h,inner); point(b,max(0,v-thickness),h,inner);
            point(b,v,h,outer);point(a,u,h,outer);
        }
    }
    private void pool(double size,double alpha,double spin){
        if(alpha<=.001 || size<.01)return;
        band(size*1.32,size*1.6,.018,.045*size,0,TAU,tint(BLACK,alpha),tint(INK,0),64);
        band(size,size*1.2,.026,.06*size,0,TAU,tint(0x020106,alpha),tint(BLACK,alpha),64);
        band(size*1.13,.27*size,.034,.06*size,0,TAU,tint(VIOLET,alpha),tint(PINK,0),64);
        for(int i=0;i<6;i++){
            double k=i/6.;
            band(size*(.46+.57*k),size*(.022+.013*i),.04+i*.003,size*.034,
                 i*2.4+spin*(.12+.023*i),1.6+i*.09,tint(i%2==0?PINK:VIOLET,alpha),tint(INK,0),24);
        }
    }
    // Thin twisting sheets curl inward on entry and peel away from the fist on exit.
    private void plume(int i,double a,double radius,double height,double w,double twist,double alpha,boolean out){
        for(int j=0;j<7;j++){
            for(int corner=0;corner<4;corner++){
                double t=(j+((corner==1||corner==2)?1:0))/7.;
                double edge=corner<2?-1:1;
                double angle=a+twist*t+.14*sin(7*t+i+f*.21);
                double r=radius*(out?.6+1.15*t*t:1-.65*t);
                double side=edge*w*(1-t)*(.8+.2*sin(t*11+i));
                int c=tint(edge<0?(i%3==0?PINK:VIOLET):BLACK,alpha*(1-t*t));
                sink.vertex(x+cos(angle)*r-sin(angle)*side,y+.04+t*height,z+sin(angle)*r+cos(angle)*side,c);
            }
        }
    }
    private void shard(double a,double r,double h,double w,double len,int color){
        double dx=w*cos(a),dz=w*sin(a),cx=x+r*cos(a),cz=z+r*sin(a);
        sink.vertex(cx-dz,y+h,cz+dx,color);sink.vertex(cx+dx*3,y+h+len,cz+dz*3,color);
        sink.vertex(cx+dz,y+h,cz-dx,color);sink.vertex(cx-dx*2,y+h-len*.6,cz-dz*2,color);
    }
    void fist(double x,double y,double z,boolean rc) {
        at(x,y,z);
        double power=rc?ease((f-32)/4)*(1-ease((f-46)/11)):ease((f-12)/4)*(1-ease((f-28)/5));
        if(power<=0)return;
        for(int i=0;i<14;i++){
            double a=TAU*i/14+f*.16;
            double t=(f*.08+i*.37)%1;
            shard(a,.29+.42*t,(t-.45)*1.35,.047*(1-t),.22,tint(i%2==0?HOT:VIOLET,power*(1-t)));
        }
    }
    void draw(double dx,double dy,double dz){
        double travel=ease((f-15)/10),fade=1-ease((f-14)/12);
        double plunge=ease(f/7)*fade;
        at(0,0,0);
        pool(1.24*plunge,plunge,-f);
        if(plunge>0) for(int i=0;i<13;i++)
            plume(i,i*2.4-f*.14,.86+.19*sin(i*7),plunge*(1.3+.68*sin(i*13+f*.32)),
                .18,-1.6,plunge,false);
        if(f>15 && f<32 && dx*dx+dz*dz>.1){
            for(int i=0;i<=14;i++){
                double k=i/14.,u=ease((f-15-6*k)/10),alpha=(1-k*.9)*(1-ease((f-25)/7));
                at(dx*u,dy*u,dz*u);
                band(.54*alpha+.13,.74,.055+.002*i,.025,0,TAU,tint(BLACK,alpha),tint(VIOLET,.05),22);
                if(i%3==0)shard(i*2.4,.4,.13+.18*sin(i+f)*alpha,.048,.24,tint(PINK,alpha));
            }
            at(dx*travel,dy*travel,dz*travel);
            pool(.65,1-ease((f-24)/6),f);
        }
        if(f<=21)return;
        at(dx,dy,dz);
        double rise=ease((f-21)/7),close=1-ease((f-43)/17),burst=ease((f-26)/6)*(1-ease((f-34)/14));
        pool((1.2+.5*burst)*rise*close,rise*close,f);
        if(f<49){
            for(int i=0;i<18;i++){
                double k=sin(i*35.7);
                plume(i,i*2.4+f*.058,.9+.48*k,burst*(2.65+1.35*sin(i*13.1+f*.17)),
                        .26+.09*k,.93,burst,true);
            }
            double shock=sat((f-28)/17);
            if(shock>0){
                double r=.56+3.15*(1-pow(1-shock,2));
                band(r,.37,.068,.05,0,TAU,tint(VIOLET,0),tint(PINK,1-shock),72);
                band(r+.045,.06,.074,.05,0,TAU,tint(LIGHT,1-shock),tint(HOT,.15),72);
            }
        }
        for(int i=0;i<44;i++){
            double t=(f-27-(i%8))/(17+i%11);
            if(t<=0 || t>=1)continue;
            double a=i*2.4+.44*t;
            shard(a,.44+t*(1.1+i%7*.34),.08+(1-(t*1.64-1)*(t*1.64-1))*(.7+i%9*.34),
                    .018+.014*(i%4),(.065+.044*(i%5))*(1-t),tint(i%3==0?LIGHT:i%3==1?VIOLET:PINK,1-t));
        }
    }
}
