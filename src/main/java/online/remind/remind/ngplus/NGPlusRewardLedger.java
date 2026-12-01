
package online.remind.remind.ngplus;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;

public final class NGPlusRewardLedger {

    private static final String ROOT = "kkremind_ngplus";
    private static final String MIGRATED = "ledger_migrated";
    private static final String AWARDED = "awarded_rewards";

    private NGPlusRewardLedger() {}

    private static CompoundTag getRoot(Player player) {
        CompoundTag persisted = player.getPersistentData()
                .getCompound(Player.PERSISTED_NBT_TAG);

        CompoundTag root = persisted.getCompound(ROOT);

        persisted.put(ROOT, root);

        player.getPersistentData().put(
                Player.PERSISTED_NBT_TAG,
                persisted
        );

        return root;
    }

    public static boolean isMigrated(Player player) {
        return getRoot(player).getBoolean(MIGRATED);
    }

    public static void setMigrated(Player player) {
        getRoot(player).putBoolean(MIGRATED, true);
    }

    public static Set<String> getAwarded(Player player) {
        Set<String> result = new HashSet<>();

        ListTag list = getRoot(player).getList(
                AWARDED,
                Tag.TAG_STRING
        );

        for (int i = 0; i < list.size(); i++) {
            result.add(list.getString(i));
        }

        return result;
    }

    public static boolean hasAwarded(
            Player player,
            String rewardKey
    ) {
        return getAwarded(player).contains(rewardKey);
    }

    public static void markAwarded(
            Player player,
            String rewardKey
    ) {
        Set<String> awarded = getAwarded(player);

        if (!awarded.add(rewardKey)) {
            return;
        }

        ListTag list = new ListTag();

        for (String key : awarded) {
            list.add(StringTag.valueOf(key));
        }

        getRoot(player).put(AWARDED, list);
    }
}
