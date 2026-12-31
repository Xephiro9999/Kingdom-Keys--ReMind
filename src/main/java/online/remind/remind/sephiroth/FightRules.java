package online.remind.remind.sephiroth;
import static online.remind.remind.sephiroth.Sephiroth.Move.*;
import online.remind.remind.sephiroth.Sephiroth.Move;
final class FightRules {
    // N_HB630 L12731/L12875. Position scale matches the imported model.
    static final double UNIT=.0105, NEAR=400*UNIT, FAR=900*UNIT;
    static int phase(float fraction){return fraction<.30f?3:fraction<.70f?2:1;}
    // KH2 motion trigger tracks use 60 Hz, independently of the pose sample rate.
    private static final int[] CUT_START={20,40,56,66,85,96,121};
    private static final int[] CUT_END={31,50,65,81,95,111,132};
    private static final int[] AIR_START={29,50,65,84};
    private static final int[] AIR_END={38,62,77,92};
    static boolean active(boolean aerial,int index,int age){
        int frame=age*3;
        return frame>=(aerial?AIR_START:CUT_START)[index] && frame<(aerial?AIR_END:CUT_END)[index];
    }
    static boolean block(int ticks){return ticks>=7 && ticks<17;}
    // Baked forward displacement of motion 201 in KH units at 20 Hz.
    private static final int[] ROOT={0,-4,-8,-11,-14,-14,3,58,88,93,100,110,124,150,190,224,244,
        258,271,288,312,343,381,423,454,461,459,472,525,582,632,675,713,746,778,800,811,811,808,
        804,799,795,792,790,788,787,787,786,786,786,786};
    static double advance(int age,int phase){
        if(age<1||age>=ROOT.length)return 0;
        int frame=age*3;
        int extra=(frame>=59&&frame<70 || frame>=97&&frame<108)?(phase==3?70:phase==2?20:0):0;
        return (ROOT[age]-ROOT[age-1]+extra*3)*UNIT;
    }
    static int ticks(int frames){return (frames+2)/3;}
    static int wave(int age,int start,int interval,int count){
        if(age<start)return -1;
        int n=(age-start)*3/interval;
        return n<count && ticks(n*interval)==age-start?n:-1;
    }

    // One instance per duel. Consume the full action list before advancing counter 16.
    static final class Brain {
        private final java.util.ArrayDeque<Move> actions=new java.util.ArrayDeque<>();
        private final java.util.function.DoubleSupplier rng;
        private int turn=-1, small;
        Brain(java.util.function.DoubleSupplier random){rng=random;}
        void reset(){small=0;transition();}
        void transition(){turn=-1;cancel();}
        void cancel(){actions.clear();}
        void add(Move... moves){for(Move m:moves)actions.addLast(m);}
        private boolean roll(double p){return rng.getAsDouble()<p;}
        private void flare(){
            if(small>=3){small=0;add(LARGE);}
            else {small++;add(FLARE);}
        }
        Move next(int phase,double range){
            if(actions.isEmpty()){
                if(phase==1)normal(range);
                else if(phase==2)hard(range);
                else superHard(range);
            }
            return actions.removeFirst();
        }
        // L11042. The two checks at middle distance are independent draws.
        private void normal(double r){
            if(turn>=3){turn=0;add(FLASH,CUT,OPEN);return;}
            turn++;
            if(r<NEAR)add(CUT,OPEN,WARP);
            else if(r<FAR){
                if(!roll(.7))add(AIR);
                else if(roll(.3))add(STALK);
                else add(CUT,OPEN,WARP);
            }else add(roll(.6)?STALK:AIR);
        }
        // L11280. W60 is shared with the revenge routines.
        private void hard(double r){
            if(turn==-1){turn=0;add(LARGE);return;}
            if(turn>=3){turn=0;add(ANGEL,FLASH);return;}
            turn++;
            if(r<NEAR){
                if(small>=3){
                    small=0;add(WARP,LARGE,OPEN,OPEN);
                    if(roll(.4))add(RUN);
                    add(CUT);
                }else add(roll(.8)?CUT:FIRE,HOP);
            }else if(r<FAR){
                if(roll(.3))add(CUT,WARP);
                else if(roll(.4)){small++;add(FLARE,OPEN,FLASH);}
                else add(AIR);
                add(RUN);
            }else if(roll(.4)){
                if(roll(.6))add(FLASH);else add(AIR,RUN);
            }else if(small>=3){
                small=0;add(LARGE,OPEN,OPEN,OPEN,FLASH);
            }else{
                small++;add(FLARE);
                if(roll(.7))add(RUN);else add(ORBIT,HOP);
            }
        }
        // L11829. POWER runs on entry, before the initial large volley.
        private void superHard(double r){
            if(turn==-1){turn=0;add(LARGE);return;}
            if(turn==3){turn++;add(ANGEL,FLASH);return;}
            if(turn>=5){turn=0;add(METEOR);return;}
            turn++;
            if(r<NEAR){
                if(roll(.6))add(CUT);else add(FLARE,FIRE);
                add(WARP);
            }else if(r<FAR){
                if(roll(.4))add(FIRE,WARP);
                else if(roll(.4))add(FLARE,FLARE,LARGE,OPEN,CUT,WARP);
                else{
                    add(ORBIT);
                    if(roll(.6))add(CUT,WARP);else add(AIR);
                }
            }else if(roll(.3))add(FLASH,FLASH);
            else if(roll(.4))add(FLARE,OPEN,AIR,WARP);
            else add(RUSH);
        }
        // L11239, L11700, L12204. A reaction cancels the chain without advancing turn.
        void revenge(int phase,double r){
            cancel();
            if(phase==1){
                if(r<FAR)add(CUT,OPEN,WARP);else add(AIR);
            }else if(r<NEAR){
                if(roll(.7))add(FIRE,WARP);else add(AIR);
            }else if(phase==2){
                if(r>=FAR)flare();
                else if(roll(.7))add(CUT,WARP);else add(AIR);
            }else if(r<FAR)add(roll(.4)?FIRE:roll(.6)?CUT:AIR);
            else if(roll(.4))add(CUT,WARP);
            else if(roll(.5))flare();
            else add(RUSH);
        }
    }
    static boolean nearSegment(double x,double z,double endX,double endZ,double px,double pz,double radius){
        double dx=endX-x,dz=endZ-z;
        double t=Math.clamp(((px-x)*dx+(pz-z)*dz)/Math.max(.00001,dx*dx+dz*dz),0,1);
        double ax=px-x-t*dx,az=pz-z-t*dz;
        return ax*ax+az*az<=radius*radius;
    }
}