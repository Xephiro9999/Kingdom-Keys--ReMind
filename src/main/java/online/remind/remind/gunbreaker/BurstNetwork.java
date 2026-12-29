package online.remind.remind.gunbreaker;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.util.function.Consumer;

public final class BurstNetwork {
    private BurstNetwork() {}
    // Installed by the client subscriber. Dedicated servers never load the HUD class.
    public static Consumer<Status> display = status -> {};

    public record Status(int id, int tick, int attempted, int hits, int target) implements CustomPacketPayload {
        static final Type<Status> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("kkremind","burst_status"));
        public Type<Status> type() { return TYPE; }
        static final StreamCodec<FriendlyByteBuf,Status> CODEC = StreamCodec.of(
                (b,s) -> { b.writeInt(s.id); b.writeInt(s.tick); b.writeByte(s.attempted);
                    b.writeByte(s.hits); b.writeInt(s.target); },
                b -> new Status(b.readInt(),b.readInt(),b.readUnsignedByte(),b.readUnsignedByte(),b.readInt()));
    }

    // No client timestamp, hit index, target or damage is trusted.
    public record Press(int id) implements CustomPacketPayload {
        static final Type<Press> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("kkremind","burst_press"));
        public Type<Press> type() { return TYPE; }
        static final StreamCodec<FriendlyByteBuf,Press> CODEC =
                StreamCodec.of((b,s) -> b.writeInt(s.id), b -> new Press(b.readInt()));
    }

    public static Consumer<Cue> effects = cue -> {};

    // 0 starts the blade, 1..3 are confirmed impacts, -1 clears visuals.
    public record Cue(int owner, int id, int tick, int kind) implements CustomPacketPayload {
        static final Type<Cue> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("kkremind","burst_fx"));
        public Type<Cue> type() { return TYPE; }
        static final StreamCodec<FriendlyByteBuf,Cue> CODEC = StreamCodec.of(
                (b,c) -> { b.writeInt(c.owner); b.writeInt(c.id); b.writeInt(c.tick); b.writeByte(c.kind); },
                b -> new Cue(b.readInt(),b.readInt(),b.readInt(),b.readByte()));
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Cue.TYPE, Cue.CODEC, (s,c) -> c.enqueueWork(() -> effects.accept(s)));
        registrar.playToClient(Status.TYPE, Status.CODEC, (s,c) -> c.enqueueWork(() -> display.accept(s)));
        registrar.playToServer(Press.TYPE, Press.CODEC, (s,c) -> c.enqueueWork(() -> {
            if (c.player() instanceof ServerPlayer player) GunbreakerFinish.press(player,s.id());
        }));
    }
}
