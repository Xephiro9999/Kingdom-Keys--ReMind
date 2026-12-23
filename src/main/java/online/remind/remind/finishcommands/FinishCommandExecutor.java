package online.remind.remind.finishcommands;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.data.WorldData;
import online.kingdomkeys.kingdomkeys.lib.Party;
import online.kingdomkeys.kingdomkeys.lib.SoAState;
import online.remind.remind.capabilities.GlobalDataRM;
import online.remind.remind.capabilities.ModDataRM;

import java.util.List;

/**
 * The shared LV1 "finish" command varies by chosen starting path:
 * WARRIOR -> Ventus: flurry of fast attacks
 * GUARDIAN -> Terra: powerful jumping attack
 * MYSTIC -> Aqua: rising magical orbs and enemy launch
 */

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
        var choice = kk.getChosen();
        if (choice == SoAState.WARRIOR) {
            return VentusFinishSequenceHandler.start(player, selectedTarget, damage);
        }
        if (choice == SoAState.GUARDIAN) {
            return TerraFinishSequenceHandler.start(player, selectedTarget, damage);
        }
        if (choice == SoAState.MYSTIC) {
            return AquaFinishSequenceHandler.start(player, selectedTarget, damage);
        }

        radialStrike(player, damage, 3.0, 0.0, ParticleTypes.CRIT, SoundEvents.PLAYER_ATTACK_CRIT);
        return true;
    }

    private static void radialStrike(
            ServerPlayer player, float damage, double radius, double knockUp,
            ParticleOptions particle, SoundEvent sound) {
        for (LivingEntity target : validTargets(player, radius)) {
            if (!target.hurt(target.damageSources().playerAttack(player),
                    damage)) continue;
            if (knockUp > 0) {
                target.push(0, knockUp, 0);
                target.hurtMarked = true;
            }
        }

        player.serverLevel().sendParticles(particle,
                player.getX(), player.getY() + 1, player.getZ(),
                55, radius * 0.5, 0.8, radius * 0.5, 0.1);
        play(player, sound, 1f);
    }

    private static void play(ServerPlayer player, SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.blockPosition(),
                sound, SoundSource.PLAYERS, 1f, pitch);
    }

    private static List<LivingEntity> validTargets(
            ServerPlayer player, double radius) {
        Party party = WorldData.get(player.getServer())
                .getPartyFromMember(player.getUUID());

        return player.level().getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                target -> target != player && target.isAlive()
                        && (party == null
                        || party.getMember(target.getUUID()) == null
                        || party.getFriendlyFire())
        );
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
