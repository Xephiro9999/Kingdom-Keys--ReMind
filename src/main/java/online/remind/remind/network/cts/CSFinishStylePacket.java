package online.remind.remind.network.cts;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.capabilities.ModDataRM;
import online.remind.remind.finishcommands.FinishCommandProgression;
import online.remind.remind.finishcommands.FinishStyle;

public record CSFinishStylePacket(String name) implements CustomPacketPayload {
    public static final Type<CSFinishStylePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID, "cs_finish_style"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CSFinishStylePacket> STREAM_CODEC =
            StreamCodec.of((buf, msg) -> buf.writeUtf(msg.name(), 16),
                    buf -> new CSFinishStylePacket(buf.readUtf(16)));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(CSFinishStylePacket msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            FinishStyle style = FinishStyle.read(msg.name());
            if (!style.name().equals(msg.name())) return;
            var data = ModDataRM.getGlobal(player);
            if (data == null || data.getFinishStyle() == style) return;
            data.setFinishStyle(style);
            FinishCommandProgression.sync(player);
        });
    }
}
