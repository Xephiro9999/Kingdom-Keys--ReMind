package online.remind.remind.network.cts;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import online.kingdomkeys.kingdomkeys.ability.ModAbilities;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.driveform.DriveForm;
import online.kingdomkeys.kingdomkeys.driveform.ModDriveForms;
import online.kingdomkeys.kingdomkeys.lib.SoAState;
import online.kingdomkeys.kingdomkeys.lib.Strings;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCSyncPlayerData;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.ability.ModAbilitiesRM;
import online.remind.remind.capabilities.GlobalDataRM;
import online.remind.remind.capabilities.ModDataRM;
import online.remind.remind.config.ModConfigs;
import online.remind.remind.lib.StringsRM;
import online.remind.remind.ngplus.NGPlusRewardGranter;
import online.remind.remind.network.PacketHandlerRM;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map.Entry;

public class CSPrestigePacket implements CustomPacketPayload {
    public static final Type<CSPrestigePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID, "cs_prestige"));
    public static final StreamCodec<FriendlyByteBuf, CSPrestigePacket> STREAM_CODEC = StreamCodec.of(CSPrestigePacket::encode, CSPrestigePacket::decode);

    public CSPrestigePacket() {
    }

    public static void encode(FriendlyByteBuf buffer, CSPrestigePacket message) {

    }

    public static CSPrestigePacket decode(FriendlyByteBuf buffer) {
        CSPrestigePacket msg = new CSPrestigePacket();

        return msg;
    }

    // Run before prestige changes level, rewards, or slot limits. Keep KK's slot keys intact.
    private static boolean returnEquipment(ServerPlayer player, PlayerData data) {
        var groups = List.of(
                data.getEquippedAccessories(), data.getEquippedArmors(),
                data.getEquippedItems(), data.getEquippedMagics()
        );
        var inventory = player.getInventory();
        var planned = new ArrayList<ItemStack>(inventory.items.size());
        for (ItemStack stack : inventory.items) {
            planned.add(stack.copy());
        }
        var stock = data.getOverflow();
        var plannedStock = new ArrayList<ItemStack>(stock.size());
        for (ItemStack stack : stock) {
            plannedStock.add(stack.copy());
        }

        var pending = new ArrayList<ItemStack>();

        for (var group : groups) {
            for (ItemStack equipped : group.values()) {
                if (equipped == null || equipped.isEmpty()) {
                    continue;
                }

                ItemStack remaining = equipped.copy();
                mergeStacks(planned, remaining, inventory.getMaxStackSize());
                if (!remaining.isEmpty()) {
                    pending.add(remaining);
                }
            }
        }

        // If space is tight, reserve empty slots for equipment that cannot stack.
        long freeSlots = planned.stream().filter(ItemStack::isEmpty).count();
        boolean usedStock = false;
        if (pending.size() > freeSlots) {
            for (ItemStack stack : pending) {
                int before = stack.getCount();
                mergeStacks(plannedStock, stack, Integer.MAX_VALUE);
                usedStock |= stack.getCount() < before;
            }
        }

        int slotIndex = 0;
        for (ItemStack stack : pending) {
            while (!stack.isEmpty()) {
                while (slotIndex < planned.size() && !planned.get(slotIndex).isEmpty()) {
                    slotIndex++;
                }

                if (slotIndex < planned.size()) {
                    int limit = Math.min(inventory.getMaxStackSize(), stack.getMaxStackSize());
                    planned.set(slotIndex++, stack.split(limit));
                } else if (plannedStock.size() < PlayerData.OVERFLOW_CAPACITY) {
                    plannedStock.add(stack.split(stack.getMaxStackSize()));
                    usedStock = true;
                } else {
                    player.sendSystemMessage(Component.literal(
                            "NG+ paused. Make room in your inventory or KK Stock, then try again."
                    ));
                    return false;
                }
            }
        }

        // Only commit after the entire loadout fits. Preserve Stock's FIFO order.
        if (usedStock) {
            stock.clear();
            stock.addAll(plannedStock);
        }

        for (int slot = 0; slot < planned.size(); slot++) {
            ItemStack stack = planned.get(slot);
            if (!ItemStack.matches(inventory.items.get(slot), stack)) {
                inventory.setItem(slot, stack);
            }
        }

        for (var group : groups) {
            group.replaceAll((slot, stack) -> ItemStack.EMPTY);
        }

        inventory.setChanged();
        if (usedStock) {
            player.sendSystemMessage(Component.literal(
                    "NG+ returned extra equipment to Kingdom Keys. Open Items > Stock to retrieve it."
            ));
        }
        return true;
    }

    private static void mergeStacks(List<ItemStack> slots, ItemStack remaining, int limit) {
        if (!remaining.isStackable()) {
            return;
        }

        for (ItemStack current : slots) {
            if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, remaining)) {
                continue;
            }

            int space = Math.min(limit, current.getMaxStackSize()) - current.getCount();
            if (space > 0) {
                int moved = Math.min(space, remaining.getCount());
                current.grow(moved);
                remaining.shrink(moved);
                if (remaining.isEmpty()) {
                    return;
                }
            }
        }
    }

    public static void handle(final CSPrestigePacket message, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            Player player = ctx.player();

            PlayerData playerData = PlayerData.get(player);
            GlobalDataRM globalData = ModDataRM.getGlobal(player);

            if (!(player instanceof ServerPlayer serverPlayer)
                    || globalData == null || playerData == null) {
                return;
            }

            if (!returnEquipment(serverPlayer, playerData)) {
                return;
            }

            // Record previously completed NG+ rewards before
            // the counters are incremented for this prestige.
            NGPlusRewardGranter.migrateExisting(serverPlayer);

            // Storing Old Choice For Bonus
            String oldChoice = String.valueOf(playerData.getChosen());

            // Until Arclight Fix is Found
            playerData.setLevel(1);
            playerData.setExperience(0);
            playerData.setMaxHP(20);
            player.setHealth(playerData.getMaxHP());
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(playerData.getMaxHP());
            playerData.setMaxMP(0);
            playerData.setMP(playerData.getMaxMP());
            playerData.setStrength(1);
            playerData.setMagic(1);
            playerData.setDefense(1);
            playerData.setMaxAP(0);
            playerData.setMaxAccessories(0);
            playerData.setMaxArmors(0);
            playerData.setMaxMagics(0);
            playerData.setMaxItems(0);

            playerData.clearAbilities();
            //playerData.setEquippedShotlock(null);

            playerData.setSoAState(SoAState.NONE);
            globalData.addPrestigeLvl(1);

            LinkedHashMap<ResourceLocation, int[]> driveForms = playerData.getDriveFormMap();
	        for (Entry<ResourceLocation, int[]> entry : driveForms.entrySet()) {
		        int dfLevel = entry.getValue()[0];
		        DriveForm form = ModDriveForms.registry.get(entry.getKey());
		        if (!form.getRegistryName().equals(DriveForm.NONE) && !form.getRegistryName().equals(DriveForm.SYNCH_BLADE)) {
			        for (int i = 1; i <= dfLevel; i++) {
				        form.getBaseAbilityForLevel(i).ifPresent(baseAbility -> {
                            playerData.addAbility(baseAbility, false);
                        });
			        }
		        }
	        }
            System.out.println("Drive Form Abilities Added!");

            //Utils.restartLevel(playerData, player);
            //Utils.restartLevel2(playerData, player); // Keep this for Drive Bonuses

            switch(oldChoice) {
                case "WARRIOR" -> {
                    globalData.addNGPWarriorCount(1);
                    globalData.addSTRBonus(ModConfigs.statBonus);
                    if (globalData.getSTRBonus() > ModConfigs.statCap) {
                        globalData.setSTRBonus(ModConfigs.statCap);
                    }
                    System.out.println("Strength Bonus: " + globalData.getSTRBonus());
                }
                case "MYSTIC" -> {
                    globalData.addNGPMysticCount(1);
                    globalData.addMAGBonus(ModConfigs.statBonus);
                    if (globalData.getMAGBonus() > ModConfigs.statCap) {
                        globalData.setMAGBonus(ModConfigs.statCap);
                    }
                    System.out.println("Magic Bonus: " + globalData.getMAGBonus());
                }
                case "GUARDIAN" -> {
                    globalData.addNGPGuardianCount(1);
                    globalData.addDEFBonus(ModConfigs.statBonus);
                    if (globalData.getDEFBonus() > ModConfigs.statCap) {
                        globalData.setDEFBonus(ModConfigs.statCap);
                    }
                    System.out.println("Defense Bonus: " + globalData.getDEFBonus());
                }
            }
            PacketHandlerRM.syncGlobalToAllAround(player, globalData);

            System.out.println("NG+ Counts: " + globalData.getNGPWarriorCount() + ", " + globalData.getNGPMysticCount() + ", " + globalData.getNGPGuardianCount());
            System.out.println("Bonus Stats: " + globalData.getSTRBonus() + ", " + globalData.getMAGBonus() + ", " + globalData.getDEFBonus());

            //player.heal(playerData.getMaxHP()); // <--- Arclight still hates this
            playerData.setMP(playerData.getMaxMP());

            //Since we cleared abilities earlier we iterate through all the perma abilities and add em back (Utils#restartLevel2 already does this, so if you reimplement it removing it from here should be safe)
            playerData.getPAbilitiesList().forEach(a -> {
                playerData.addAbility(a,false);
            });

            // NG+ Bonus Abilities
            NGPlusRewardGranter.reconcile(serverPlayer);

            playerData.getStrengthStat().removeModifier("NG+ Bonus");
            playerData.getMagicStat().removeModifier("NG+ Bonus");
            playerData.getDefenseStat().removeModifier("NG+ Bonus");
            playerData.getStrengthStat().removeModifier("sacrifice");
            playerData.getMagicStat().removeModifier("sacrifice");
            playerData.getDefenseStat().removeModifier("sacrifice");

            if (globalData.getNGPEnabled() == 1) {
	            playerData.getStrengthStat().addModifier("NG+ Bonus", Math.min(globalData.getSTRBonus(), ModConfigs.statCap), true, false);
	            playerData.getMagicStat().addModifier("NG+ Bonus", Math.min(globalData.getMAGBonus(), ModConfigs.statCap), true, false);
	            playerData.getDefenseStat().addModifier("NG+ Bonus", Math.min(globalData.getDEFBonus(), ModConfigs.statCap), true, false);
            }

            int addedHP = 2 * globalData.getPrestigeLvl();
            int addedMP = 2 * globalData.getPrestigeLvl();

	        playerData.addMaxHP(Math.min(addedHP, ModConfigs.hpCap));
	        playerData.addMaxMP(Math.min(addedMP, ModConfigs.mpCap));

            //System.out.println("Prestige Level: " + globalData.getPrestigeLvl());
            PacketHandler.sendTo(new SCSyncPlayerData(player), (ServerPlayer) player);
            PacketHandlerRM.syncGlobalToAllAround(player, globalData);

            System.out.println("Perma abilities kept: "+playerData.getPAbilitiesList());
            });
        }

        @Override
        public Type<? extends CustomPacketPayload> type () {
            return TYPE;
    }
}
