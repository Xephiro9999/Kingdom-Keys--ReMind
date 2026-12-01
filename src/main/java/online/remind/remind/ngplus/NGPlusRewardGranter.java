
package online.remind.remind.ngplus;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import online.kingdomkeys.kingdomkeys.ability.ModAbilities;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;

import online.remind.remind.capabilities.GlobalDataRM;
import online.remind.remind.capabilities.ModDataRM;

import java.util.HashMap;
import java.util.Map;

public final class NGPlusRewardGranter {

    private NGPlusRewardGranter() {}

    // One stable identity for a reward within a cycle.
    private static String rewardKey(
            String choice,
            int cycle,
            ResourceLocation ability,
            int occurrence
    ) {
        return choice + "|" + cycle + "|"
                + ability + "|" + occurrence;
    }

    // Get the number of completed NG+ cycles.
    private static int getCompletedCycles(
            GlobalDataRM data,
            String choice
    ) {
        return switch (choice) {
            case "COMMON" -> data.getPrestigeLvl() > 0 ? 1 : 0;
            case "WARRIOR" -> data.getNGPWarriorCount();
            case "MYSTIC" -> data.getNGPMysticCount();
            case "GUARDIAN" -> data.getNGPGuardianCount();
            default -> 0;
        };
    }

    // Walk through every eligible reward entry.
    private static void processRewards(
            ServerPlayer player,
            String choice,
            int completedCycles,
            boolean grantMissing
    ) {
        PlayerData playerData = PlayerData.get(player);
        NGPlusRewardData data = NGPlusRewardLoader.getData();

        for (int cycle = 1; cycle <= completedCycles; cycle++) {

            Map<ResourceLocation, Integer> occurrences =
                    new HashMap<>();

            for (NGPlusRewardData.Reward reward :
                    data.getRewards(choice, cycle)) {

                ResourceLocation ability = reward.ability();

                int occurrence = occurrences.merge(
                        ability, 1, Integer::sum
                );

                String key = rewardKey(
                        choice, cycle, ability, occurrence
                );

                if (NGPlusRewardLedger.hasAwarded(player, key)) {
                    continue;
                }

                // Migration: record existing eligibility only.
                if (!grantMissing) {
                    NGPlusRewardLedger.markAwarded(player, key);
                    continue;
                }

                // Don't record a reward with an invalid ID.
                if (ModAbilities.registry.get(ability) == null) {
                    System.err.println(
                            "[Re:Mind NG+] Unknown ability: " + ability
                    );
                    continue;
                }

                // A unique ability might already have been
                // obtained through another progression system.
                if (reward.unique()
                        && playerData.getPAbilitiesList()
                        .contains(ability)) {

                    NGPlusRewardLedger.markAwarded(player, key);
                    continue;
                }

                playerData.addPAbility(ability);

                NGPlusRewardLedger.markAwarded(player, key);

                System.out.println(
                        "[Re:Mind NG+] Granted "
                                + ability
                                + " to "
                                + player.getName().getString()
                                + " ("
                                + choice
                                + " cycle "
                                + cycle
                                + ")"
                );
            }
        }
    }

    // Called once for characters without a ledger.
    public static void migrateExisting(ServerPlayer player) {

        if (NGPlusRewardLedger.isMigrated(player)) {
            return;
        }

        GlobalDataRM globalData = ModDataRM.getGlobal(player);

        if (globalData == null) {
            return;
        }

        for (String choice :
                new String[]{"COMMON", "WARRIOR", "MYSTIC", "GUARDIAN"}) {

            processRewards(
                    player,
                    choice,
                    getCompletedCycles(globalData, choice),
                    false
            );
        }

        NGPlusRewardLedger.setMigrated(player);

        System.out.println(
                "[Re:Mind NG+] Migrated existing reward history for "
                        + player.getName().getString()
        );
    }

    // Called after NG+ or after a datapack reload.
    public static void reconcile(ServerPlayer player) {

        if (!NGPlusRewardLedger.isMigrated(player)) {
            migrateExisting(player);
            return;
        }

        GlobalDataRM globalData = ModDataRM.getGlobal(player);

        if (globalData == null) {
            return;
        }

        for (String choice :
                new String[]{"COMMON", "WARRIOR", "MYSTIC", "GUARDIAN"}) {

            processRewards(
                    player,
                    choice,
                    getCompletedCycles(globalData, choice),
                    true
            );
        }

        PacketHandler.sendTo(
                new SCSyncPlayerData(player),
                player
        );
    }
}
