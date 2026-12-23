package online.remind.remind.network.stc;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.lib.StringsRM;
import online.remind.remind.network.PacketHandlerRM;

import java.util.Map;

public record SCComboCommands(int bash, int finish, int slam) implements CustomPacketPayload {
    private static final ResourceLocation BASH = ResourceLocation.parse(StringsRM.ArsBashRC);
    private static final ResourceLocation FINISH = ResourceLocation.parse(StringsRM.ArsFinishRC);
    private static final ResourceLocation SLAM = ResourceLocation.parse(StringsRM.AerialSlamRC);

    public static final Type<SCComboCommands> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID, "combo_commands"));
    public static final StreamCodec<FriendlyByteBuf, SCComboCommands> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SCComboCommands::bash,
            ByteBufCodecs.VAR_INT, SCComboCommands::finish,
            ByteBufCodecs.VAR_INT, SCComboCommands::slam,
            SCComboCommands::new);

    @Override
    public Type<SCComboCommands> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player) {
        var commands = PlayerData.get(player).getReactionCommands();
        var packet = new SCComboCommands(commands.getOrDefault(BASH, 0),
                commands.getOrDefault(FINISH, 0), commands.getOrDefault(SLAM, 0));
        KingdomKeysReMind.LOGGER.info("[ComboRC] server {} {}", player.getScoreboardName(), packet);
        PacketHandlerRM.sendTo(packet, player);
    }

    public static void handle(SCComboCommands packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            if (player == null || !player.level().isClientSide()) return;
            var commands = PlayerData.get(player).getReactionCommands();
            KingdomKeysReMind.LOGGER.info("[ComboRC] client received {} before={}", packet, commands);
            packet.apply(commands);
            KingdomKeysReMind.LOGGER.info("[ComboRC] client after={}", commands);
        });
    }

    // KK selects commands by index. Keep existing entries in their original positions.
    void apply(Map<ResourceLocation, Integer> commands) {
        update(commands, BASH, bash);
        update(commands, FINISH, finish);
        update(commands, SLAM, slam);
    }

    private static void update(Map<ResourceLocation, Integer> commands, ResourceLocation id, int ticks) {
        if (ticks > 0) commands.put(id, ticks);
        else commands.remove(id);
    }
}
