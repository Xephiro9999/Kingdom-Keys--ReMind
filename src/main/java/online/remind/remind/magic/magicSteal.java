
package online.remind.remind.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import online.kingdomkeys.kingdomkeys.ability.ModAbilities;
import online.kingdomkeys.kingdomkeys.client.sound.ModSounds;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.magic.Magic;
import online.kingdomkeys.kingdomkeys.network.PacketHandler;
import online.kingdomkeys.kingdomkeys.network.stc.SCShowOverlayPacket;

import java.util.List;

public class magicSteal extends Magic {

    // ============================================================
    // PROJECT: KEYBLADE - STEAL CONFIGURATION
    // ============================================================

    private static final double BASE_CHANCE = 35.0D;
    private static final double LUCKY_STRIKE_BONUS = 5.0D;
    private static final double LOOTING_BONUS = 3.0D;
    private static final double FAILURE_BONUS = 10.0D;
    private static final double MAX_CHANCE = 85.0D;

    private static final double ITEM_WEIGHT = 0.75D;
    private static final double TARGET_RANGE = 6.0D;

    // Independent reward flags.
    private static final String STEAL_ITEM_SUCCESS =
            "kkremind_steal_item_success";

    private static final String STEAL_MUNNY_SUCCESS =
            "kkremind_steal_munny_success";

    private static final String STEAL_FAILURES =
            "kkremind_steal_failures";

    // Compatibility with previously stolen mobs.
    private static final String LEGACY_STEAL_SUCCESS =
            "kkremind_steal_success";

    public magicSteal(
            ResourceLocation registryName,
            boolean hasToSelect,
            int tier,
            ResourceLocation gmAbility
    ) {
        super(registryName, hasToSelect, null);
        setTier(tier);
    }

    // ============================================================
    // MAIN SPELL
    // ============================================================

    @Override
    public void magicUse(
            LivingEntity player,
            LivingEntity caster,
            float fullMPBlastMult,
            LivingEntity lockOnEntity
    ) {

        if (!(caster instanceof ServerPlayer serverPlayer)) {
            return;
        }

        ServerLevel level = serverPlayer.serverLevel();

        // ========================================================
        // TARGETING - KEEP WORKING FALLBACK
        // ========================================================

        Mob target = lockOnEntity instanceof Mob mob
                ? mob
                : null;

        if (target == null) {

            Vec3 eyePos = serverPlayer.getEyePosition();
            Vec3 look = serverPlayer.getLookAngle();

            Vec3 endPos = eyePos.add(
                    look.scale(TARGET_RANGE)
            );

            AABB searchBox = serverPlayer.getBoundingBox()
                    .expandTowards(look.scale(TARGET_RANGE))
                    .inflate(1.0D);

            EntityHitResult hit =
                    ProjectileUtil.getEntityHitResult(
                            serverPlayer,
                            eyePos,
                            endPos,
                            searchBox,
                            entity -> entity instanceof Mob
                                    && entity.isAlive()
                                    && entity != serverPlayer,
                            0.0D
                    );

            if (hit != null
                    && hit.getEntity() instanceof Mob foundMob) {
                target = foundMob;
            }
        }

        if (target == null || !target.isAlive()) {
            sendFailure(
                    serverPlayer,
                    "No valid enemy to steal from!"
            );
            return;
        }

        if (target.level() != level) {
            sendFailure(
                    serverPlayer,
                    "Target is in another dimension!"
            );
            return;
        }

        // ========================================================
        // CHECK INDEPENDENT REWARD FLAGS
        // ========================================================

        boolean itemStolen =
                target.getPersistentData()
                        .getBoolean(STEAL_ITEM_SUCCESS)
                        || target.getPersistentData()
                        .getBoolean(LEGACY_STEAL_SUCCESS);

        boolean munnyStolen =
                target.getPersistentData()
                        .getBoolean(STEAL_MUNNY_SUCCESS);

        if (itemStolen && munnyStolen) {
            sendFailure(
                    serverPlayer,
                    "Nothing left to steal!"
            );
            return;
        }

        // ========================================================
        // SELECT REWARD BEFORE CHANCE CALCULATION
        // ========================================================

        boolean stealItem;

        if (itemStolen) {
            stealItem = false;

        } else if (munnyStolen) {
            stealItem = true;

        } else {
            stealItem =
                    serverPlayer.getRandom().nextDouble()
                            < ITEM_WEIGHT;
        }

        // ========================================================
        // PLAYER STATS AND ENCHANTMENTS
        // ========================================================

        PlayerData casterData =
                PlayerData.get(serverPlayer);

        int luckyStrikes =
                casterData.getNumberOfAbilitiesEquipped(
                        ModAbilities.LUCKY_STRIKE
                );

        // Read the player's MAIN-HAND weapon.
        // Uses the gameplay enchantment level, so compatible
        // enchantment modifications can be respected.
        int lootingLevel = getLootingLevel(serverPlayer);

        int failures =
                target.getPersistentData()
                        .getInt(STEAL_FAILURES);

        double chance = calculateStealChance(
                luckyStrikes,
                lootingLevel,
                failures,
                stealItem
        );

        // ========================================================
        // SUCCESS CHECK
        // ========================================================

        double roll =
                serverPlayer.getRandom().nextDouble() * 100.0D;

        if (roll >= chance) {

            registerFailure(target);

            sendFailure(
                    serverPlayer,
                    "Steal failed!"
            );

            return;
        }

        // ========================================================
        // ATTEMPT SELECTED REWARD
        // ========================================================

        boolean success;

        if (stealItem) {

            success = tryStealItem(
                    serverPlayer,
                    target
            );

            // If an item loot roll produces nothing,
            // try the available Munny reward instead.
            //
            // IMPORTANT: Re-roll using the chance WITHOUT
            // Looting so Looting never boosts Munny stealing.
            if (!success && !munnyStolen) {

                double munnyChance =
                        calculateStealChance(
                                luckyStrikes,
                                0,
                                failures,
                                false
                        );

                double munnyRoll =
                        serverPlayer.getRandom()
                                .nextDouble() * 100.0D;

                if (munnyRoll < munnyChance) {

                    success = stealMunny(
                            serverPlayer,
                            target,
                            casterData
                    );
                }
            }

        } else {

            success = stealMunny(
                    serverPlayer,
                    target,
                    casterData
            );
        }

        // ========================================================
        // COMPLETE ATTEMPT
        // ========================================================

        if (success) {

            target.getPersistentData().putInt(
                    STEAL_FAILURES,
                    0
            );

            level.playSound(
                    null,
                    serverPlayer.getX(),
                    serverPlayer.getY(),
                    serverPlayer.getZ(),
                    ModSounds.itemget.get(),
                    SoundSource.PLAYERS,
                    1.0F,
                    1.0F
            );

        } else {

            registerFailure(target);

            sendFailure(
                    serverPlayer,
                    "Nothing could be stolen!"
            );
        }
    }

    // ============================================================
    // LOOTING ENCHANTMENT LOOKUP
    // ============================================================

    private static int getLootingLevel(ServerPlayer player) {

        ItemStack weapon = player.getMainHandItem();

        if (weapon.isEmpty()) {
            return 0;
        }

        var enchantments = player.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT);

        var looting = enchantments.getOrThrow(
                Enchantments.LOOTING
        );

        return Math.max(
                0,
                weapon.getEnchantmentLevel(looting)
        );
    }

    // ============================================================
    // STEAL CHANCE CALCULATION
    // ============================================================

    private static double calculateStealChance(
            int luckyStrikes,
            int lootingLevel,
            int failures,
            boolean stealItem
    ) {

        double chance =
                BASE_CHANCE
                        + luckyStrikes * LUCKY_STRIKE_BONUS
                        + failures * FAILURE_BONUS;

        // Looting applies ONLY to item steals.
        if (stealItem) {
            chance += lootingLevel * LOOTING_BONUS;
        }

        return Math.max(
                0.0D,
                Math.min(MAX_CHANCE, chance)
        );
    }

    // ============================================================
    // ITEM STEAL
    // ============================================================

    private static boolean tryStealItem(
            ServerPlayer player,
            Mob target
    ) {

        ServerLevel level = player.serverLevel();
        MinecraftServer server = level.getServer();

        if (server == null) {
            return false;
        }

        ResourceKey<LootTable> lootKey =
                target.getLootTable();

        LootTable lootTable =
                server.reloadableRegistries()
                        .getLootTable(lootKey);

        if (lootTable == null) {
            return false;
        }

        // Player attack context allows normal mob
        // loot conditions to inspect the attacking player.
        //
        // Minecraft's loot table may already apply Looting
        // to eligible drops. Do not multiply stack sizes
        // manually or Looting may be applied twice.

        LootParams.Builder lootBuilder =
                new LootParams.Builder(level)

                        .withParameter(
                                LootContextParams.THIS_ENTITY,
                                target
                        )

                        .withParameter(
                                LootContextParams.ORIGIN,
                                target.position()
                        )

                        .withParameter(
                                LootContextParams.DAMAGE_SOURCE,
                                level.damageSources()
                                        .playerAttack(player)
                        )

                        .withOptionalParameter(
                                LootContextParams.ATTACKING_ENTITY,
                                player
                        )

                        .withOptionalParameter(
                                LootContextParams.DIRECT_ATTACKING_ENTITY,
                                player
                        )

                        .withOptionalParameter(
                                LootContextParams.LAST_DAMAGE_PLAYER,
                                player
                        )

                        .withLuck(player.getLuck());

        LootParams lootParams =
                lootBuilder.create(
                        LootContextParamSets.ENTITY
                );

        List<ItemStack> validLoot =
                lootTable.getRandomItems(lootParams)
                        .stream()
                        .filter(stack -> !stack.isEmpty())
                        .toList();

        if (validLoot.isEmpty()) {
            return false;
        }

        // Award exactly one generated stack.
        ItemStack stolen = validLoot.get(
                player.getRandom().nextInt(validLoot.size())
        ).copy();

        ItemStack reward = stolen.copy();

        // Inventory.add can partially insert a stack.
        player.getInventory().add(stolen);

        if (!stolen.isEmpty()) {
            player.drop(stolen.copy(), false);
        }

        target.getPersistentData().putBoolean(
                STEAL_ITEM_SUCCESS,
                true
        );

        player.displayClientMessage(
                Component.literal("✦ Stolen: ")
                        .withStyle(ChatFormatting.AQUA)
                        .append(reward.getHoverName())
                        .append(
                                Component.literal(
                                        " x" + reward.getCount()
                                )
                        ),
                true
        );

        return true;
    }

    // ============================================================
    // MUNNY STEAL
    // ============================================================

    private static boolean stealMunny(
            ServerPlayer player,
            Mob target,
            PlayerData casterData
    ) {

        if (target.getPersistentData()
                .getBoolean(STEAL_MUNNY_SUCCESS)) {
            return false;
        }

        int amount = calculateStolenMunny(
                player,
                target
        );

        if (amount <= 0) {
            return false;
        }

        casterData.setMunny(
                casterData.getMunny() + amount
        );

        PacketHandler.sendTo(
                new SCShowOverlayPacket("munny", amount),
                player
        );

        target.getPersistentData().putBoolean(
                STEAL_MUNNY_SUCCESS,
                true
        );

        player.displayClientMessage(
                Component.literal(
                        "✦ Stolen: " + amount + " Munny!"
                ).withStyle(ChatFormatting.GOLD),
                true
        );

        return true;
    }

    // ============================================================
    // MUNNY VALUE
    // ============================================================

    private static int calculateStolenMunny(
            ServerPlayer player,
            Mob target
    ) {

        float maxHealth = target.getMaxHealth();

        int minimum;
        int maximum;

        if (maxHealth <= 20.0F) {
            minimum = 5;
            maximum = 15;

        } else if (maxHealth <= 50.0F) {
            minimum = 10;
            maximum = 30;

        } else if (maxHealth <= 100.0F) {
            minimum = 20;
            maximum = 50;

        } else if (maxHealth <= 250.0F) {
            minimum = 40;
            maximum = 90;

        } else {
            minimum = 60;
            maximum = 120;
        }

        return minimum
                + player.getRandom().nextInt(
                maximum - minimum + 1
        );
    }

    // ============================================================
    // FAILURE TRACKING
    // ============================================================

    private static void registerFailure(Mob target) {

        int failures = target.getPersistentData()
                .getInt(STEAL_FAILURES);

        target.getPersistentData().putInt(
                STEAL_FAILURES,
                failures + 1
        );
    }

    // ============================================================
    // ERROR FEEDBACK
    // ============================================================

    private static void sendFailure(
            ServerPlayer player,
            String message
    ) {

        player.displayClientMessage(
                Component.literal(message)
                        .withStyle(ChatFormatting.RED),
                true
        );

        player.serverLevel().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                ModSounds.error.get(),
                SoundSource.PLAYERS,
                1.0F,
                1.0F
        );
    }

    // ============================================================
    // SPELL SOUND
    // ============================================================

    @Override
    public void playMagicCastSound(
            LivingEntity player,
            LivingEntity caster
    ) {
        // Feedback sounds handled by the spell.
    }
}
