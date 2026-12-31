package online.remind.remind.finishcommands;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.remind.remind.capabilities.GlobalDataRM;
import online.remind.remind.capabilities.ModDataRM;


/** Level 1 is one shared command with a per-player style. */
public final class FinishCommandExecutor {
    private FinishCommandExecutor() {}

    public static boolean execute(ServerPlayer player, LivingEntity selectedTarget) {
        PlayerData kk = PlayerData.get(player);
        GlobalDataRM data = ModDataRM.getGlobal(player);
        if (kk == null || data == null || !player.isAlive()) return false;

        String id = data.getEquippedFinishCommand();
        if (id == null || !FinishCommandRegistry.isRegistered(id)
                || !data.hasFinishCommand(id)) {
            id = "finish";
        }

        float damage = Math.max(1f,
                (kk.getMagic(true) + kk.getStrength(true)) / 2f);

        if (!isImplemented(id)) {
            FinishCommandDefinition command =
                    FinishCommandRegistry.get(id);

            String name = command != null
                    ? command.name()
                    : id;

            player.displayClientMessage(
                    Component.literal(
                            name + " is not implemented yet!"
                    ).withStyle(ChatFormatting.YELLOW),
                    true
            );
        }

        return switch (id) {
            case "rising_rock_1" -> LevelTwoFinishSequenceHandler.startRisingRock(player, selectedTarget, damage);
            case "air_flair_1" -> LevelTwoFinishSequenceHandler.startAirFlair(player, selectedTarget, damage);
            case "magic_pulse_1" -> LevelTwoFinishSequenceHandler.startMagicPulse(player, selectedTarget, damage);
            case "heat_slash_1" -> HeatGoldFinishSequenceHandler.startHeatSlash(player, kk, selectedTarget, damage);
            case "gold_rush" -> HeatGoldFinishSequenceHandler.startGoldRush(player, selectedTarget, damage);
            default -> executeLevelOneFinish(player, kk, selectedTarget, damage);
        };
    }

    private static boolean executeLevelOneFinish(
            ServerPlayer player, PlayerData kk, LivingEntity selectedTarget, float damage
    ) {
        FinishStyle style = ModDataRM.getGlobal(player).getFinishStyle().resolve(kk.getChosen());
        return switch (style) {
            case VENTUS -> VentusFinishSequenceHandler.start(player, selectedTarget, damage);
            case AQUA -> AquaFinishSequenceHandler.start(player, selectedTarget, damage);
            case TERRA -> TerraFinishSequenceHandler.start(player, selectedTarget, damage);
            case PATH -> throw new IllegalStateException("Unresolved finish style");
        };
    }

    public static boolean isImplemented(String id) {
        if (id == null) return false;

        return switch (id) {
            case "finish",
                 "rising_rock_1",
                 "air_flair_1",
                 "magic_pulse_1",
                 "heat_slash_1",
                 "gold_rush" -> true;

            default -> false;
        };
    }

}
