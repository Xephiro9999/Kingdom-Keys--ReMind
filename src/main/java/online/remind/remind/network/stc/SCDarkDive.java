package online.remind.remind.network.stc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.integration.epicfight.init.DarkHandRenderer;

public record SCDarkDive(int player,Vec3 origin,Vec3 exit,int tick) implements CustomPacketPayload {
    public static final Type<SCDarkDive> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID,"dark_dive"));
    public static final StreamCodec<RegistryFriendlyByteBuf,SCDarkDive> CODEC=StreamCodec.of(
        (b,v)->{b.writeVarInt(v.player);b.writeVec3(v.origin);b.writeVec3(v.exit);b.writeInt(v.tick);},
        b->new SCDarkDive(b.readVarInt(),b.readVec3(),b.readVec3(),b.readInt()));
    @Override public Type<SCDarkDive> type(){return TYPE;}
    public static void send(ServerPlayer player,Vec3 origin,int tick) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,new SCDarkDive(player.getId(),origin,player.position(),tick));
    }
    public static void handle(SCDarkDive msg,IPayloadContext context) {
        context.enqueueWork(()->{
            if(context.player()!=null && context.player().level().getEntity(msg.player) instanceof net.minecraft.world.entity.player.Player p)
                DarkHandRenderer.sync(p,msg.origin,msg.exit,msg.tick);
        });
    }
}
