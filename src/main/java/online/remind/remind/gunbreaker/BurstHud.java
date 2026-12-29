package online.remind.remind.gunbreaker;

import online.kingdomkeys.kingdomkeys.handler.InputHandler;
import online.kingdomkeys.kingdomkeys.api.event.client.KKInputEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import static online.remind.remind.gunbreaker.BurstTiming.*;

@EventBusSubscriber(modid="kkremind", value=Dist.CLIENT)
public final class BurstHud {
    private BurstHud() {}
    private static BurstNetwork.Status state;
    private static int elapsed;

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        BurstNetwork.display = BurstHud::receive;
        BurstNetwork.effects = BurstEffects::cue;
    }

    private static void receive(BurstNetwork.Status s) {
        if (s.tick()<0) {
            if (state!=null && state.id()==s.id()) state=null;
            return;
        }
        if (state==null || state.id()!=s.id() || Math.abs(s.tick()-elapsed)>2) elapsed=s.tick();
        if (state==null || state.id()!=s.id()) BurstEffects.clearLocal();
        state=s;
    }

    @SubscribeEvent
    public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) { state=null; BurstEffects.clear(); }

    @SubscribeEvent
    public static void movement(MovementInputUpdateEvent e) {
        if (state==null || elapsed>=LION+82) return;
        var in=e.getInput();
        in.forwardImpulse=0;
        in.leftImpulse=0;
        in.jumping=false;
        in.shiftKeyDown=false;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc=Minecraft.getInstance();
        if (mc.player==null || !mc.player.isAlive() || elapsed>END+10) state=null;
        if (state!=null && !mc.isPaused()) elapsed++;
    }

    @SubscribeEvent
    public static void claim(KKInputEvent.Pre event) {
        if (state!=null && event.getKeybind()==InputHandler.Keybinds.REACTION_COMMAND)
            event.setCanceled(true);
    }

    private static void press() {
        if (state!=null && elapsed>=GAUGE && elapsed<LION && Minecraft.getInstance().screen==null)
            PacketDistributor.sendToServer(new BurstNetwork.Press(state.id()));
    }

    @SubscribeEvent
    public static void key(InputEvent.Key e) {
        if (state!=null && e.getAction()==GLFW.GLFW_PRESS
                && InputHandler.Keybinds.REACTION_COMMAND.getKeybind().matches(e.getKey(),e.getScanCode())) press();
    }

    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Pre e) {
        if (state!=null && e.getAction()==GLFW.GLFW_PRESS
                && InputHandler.Keybinds.REACTION_COMMAND.getKeybind().matchesMouse(e.getButton())) {
            press();
            e.setCanceled(true);
        }
    }

    static BurstNetwork.Status status() { return state; }
    static float time(float partial) { return elapsed+partial; }

    private static void ribbon(GuiGraphics g,int x,int y,int w,int h,int rgb) {
        for(int i=-w;i<w;i++) {
            int alpha=(int)(212*Math.min(1,(w-Math.abs(i))/(w*.54f)));
            g.fill(x+i,y,x+i+1,y+h,(alpha<<24)|rgb);
        }
    }

    private static void title(GuiGraphics g,int x,int y,String text,int color,float scale) {
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(scale,scale,1);
        g.drawCenteredString(Minecraft.getInstance().font,net.minecraft.network.chat.Component.literal(text)
                .withStyle(net.minecraft.ChatFormatting.BOLD,net.minecraft.ChatFormatting.ITALIC),0,0,color);
        g.pose().popPose();
    }

    @SubscribeEvent
    public static void draw(RenderGuiEvent.Post event) {
        Minecraft mc=Minecraft.getInstance();
        if (state==null || mc.player==null || mc.options.hideGui) return;
        GuiGraphics g=event.getGuiGraphics();
        int mid=g.guiWidth()/2, y=Math.min(g.guiHeight()-44,Math.round(g.guiHeight()*.712F));
        float t=time(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        float scale=Math.clamp(g.guiWidth()/420F,.85F,1.55F);
        if(t<31 || (state.hits()==PERFECT && t>=LION && t<LION+59)) {
            int top=Math.max(5,g.guiHeight()/21);
            int half=Math.round(g.guiWidth()*.22F);
            g.fill(mid-half,top,mid+half,top+13,0xae101427);
            g.fill(mid-half,top,mid+half,top+1,0xbcb2bcdb);
            g.fill(mid-half,top+12,mid+half,top+13,0xbcb2bcdb);
            g.drawCenteredString(mc.font,t<LION?"Renzokuken":"Lion Heart",mid,top+3,0xffffffff);
        }
        if(t>=LION) {
            if(state.hits()==PERFECT && t<LION+22) {
                ribbon(g,mid,y-2,g.guiWidth()/3,(int)(16*scale),0x411175);
                title(g,mid,y,"Perfect!",0xfff8edff,1.32F*scale);
            }
            return;
        }
        if(t<GAUGE) {
            if(t>=31) {
                ribbon(g,mid,y-2,g.guiWidth()/2,14,0x172869);
                String key=InputHandler.Keybinds.REACTION_COMMAND.getKeybind().getTranslatedKeyMessage().getString();
                g.drawCenteredString(mc.font,"Watch your timing and press ["+key+"]!",mid,y+1,0xfff6f5ff);
            }
            return;
        }
        int width=Math.round(g.guiWidth()*.686F), h=Math.clamp(Math.round(g.guiHeight()*.068F),10,28);
        int left=mid-width/2,right=left+width,center=left+Math.round(width*.186F);
        float speed=width/23F;
        int half=Math.round(speed*2);
        int rim=0xff979cb3, zone=0xff181928;
        for(int i=0;i<COUNT;i++) {
            int mask=1<<i;
            float age=t-cue(i);
            if((state.attempted()&mask)!=0 && age>=-3 && age<4) {
                boolean good=(state.hits()&mask)!=0;
                rim=good?0xfffff453:0xffff6870;
                zone=good?0xffafa900:0xff962740;
            }
        }
        int edge=Math.max(1,h/12);
        g.fill(left-edge,y-edge,right+edge,y+h+edge,rim);
        g.fill(left,y,right,y+h,0xf5000006);
        g.fill(center-half,y,center+half,y+h,zone);
        for(int x:new int[]{center-half,center+half}) {
            g.fill(x,y,x+edge,y+h,rim);
            g.fill(x-1,y,x+edge+1,y+2,rim);
            g.fill(x-1,y+h-2,x+edge+1,y+h,rim);
        }
        for(int i=0;i<COUNT;i++) {
            int x=Math.round(center+(cue(i)-.5F-t)*speed);
            if ((state.attempted()&(1<<i))!=0) continue;
            int tail=Math.max(10,width/9);
            for(int j=0;j<tail;j++) {
                if (x+j<left || x+j>=right) continue;
                int alpha=Math.round(250*(1-j/(float)tail));
                g.fill(x+j,y+1,x+j+1,y+h-1,j<edge?0xff71f7ff:(alpha<<24)|0x1710fc);
            }
        }
        title(g,center,y-Math.round(12*scale),"Trigger",rim==0xff979cb3?0xffffe99a:rim,scale);
    }
}
