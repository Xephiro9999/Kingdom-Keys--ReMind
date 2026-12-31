package online.remind.remind.integration.epicfight.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import online.kingdomkeys.kingdomkeys.data.PlayerData;
import online.kingdomkeys.kingdomkeys.driveform.DriveForm;
import online.kingdomkeys.kingdomkeys.integration.epicfight.enums.HandStyle;
import online.kingdomkeys.kingdomkeys.integration.epicfight.enums.KKStyles;
import online.kingdomkeys.kingdomkeys.integration.epicfight.style.KKFightingStyle;
import online.kingdomkeys.kingdomkeys.integration.epicfight.style.KKStyleRegistry;
import online.kingdomkeys.kingdomkeys.item.KeybladeItem;
import online.kingdomkeys.kingdomkeys.item.organization.IOrgWeapon;
import online.kingdomkeys.kingdomkeys.lib.KKSupplier;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.driveform.ModDriveFormsRM;
import online.remind.remind.integration.epicfight.style.ModFightingStylesRM;
import yesman.epicfight.api.ex_cap.provider.ProviderConditional;
import yesman.epicfight.registry.deferred.ProviderConditionalRegister;
import yesman.epicfight.registry.deferred.holders.DeferredConditional;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public class EpicRMConditionals {
    public static final ProviderConditionalRegister CONDITIONALS = ProviderConditionalRegister.create(KingdomKeysReMind.MODID);

    private static boolean isWeapon(ItemStack stack) {
        return stack.getItem() instanceof KeybladeItem || stack.getItem() instanceof IOrgWeapon;
    }

    static boolean rageActive(LivingEntityPatch<?> patch) {
        Player p = playerOf(patch);
        if (p == null || !(p.getMainHandItem().isEmpty() || p.getMainHandItem().getItem() instanceof KeybladeItem)) return false;
        PlayerData d = PlayerData.get(p);
        return d != null && d.isFormActive(ModDriveFormsRM.RAGE);
    }

    private static boolean armed(Player player) {
        return isWeapon(player.getMainHandItem()) || isWeapon(player.getOffhandItem());
    }

    private static Player playerOf(LivingEntityPatch<?> livingEntityPatch) {
        return livingEntityPatch != null && livingEntityPatch.getOriginal() instanceof Player player ? player : null;
    }

    private static boolean inForm(LivingEntityPatch<?> livingEntityPatch, KKSupplier<DriveForm> form) {
        Player player = playerOf(livingEntityPatch);

        if (player == null) {
            return false;
        }

        PlayerData data = PlayerData.get(player);
        return data != null && data.isFormActive(form) && armed(player);
    }

    public static boolean styleActive(LivingEntityPatch<?> livingEntityPatch, ResourceLocation id) {
        Player player = playerOf(livingEntityPatch);
        KKFightingStyle style = KKStyleRegistry.get(id);

        if (player == null || style == null) {
            return false;
        }

        PlayerData data = PlayerData.get(player);

        if (data == null) {
            return false;
        }

        boolean canUseStyle =
                data.noFormActive()
                        || ModDriveFormsRM.styles.contains(data.getActiveDriveForm());

        if (!canUseStyle || !KKStyleRegistry.isChosen(player, id)) {
            return false;
        }

        boolean offhandKeyblade =
                player.getOffhandItem().getItem() instanceof KeybladeItem;

        return offhandKeyblade == (style.getHand() == HandStyle.DUAL);
    }


    public static final DeferredConditional TWILIGHT_FORM_STYLE = CONDITIONALS.registerConditional("twilight_form_style", () ->
            ProviderConditional.createCustom(RMStyle.TWILIGHT_FORM, livingEntityPatch -> inForm(livingEntityPatch, ModDriveFormsRM.TWILIGHT), true)
    );
    public static final DeferredConditional LIGHT_FORM_STYLE = CONDITIONALS.registerConditional("light_form_style", () ->
            ProviderConditional.createCustom(RMStyle.LIGHT_FORM, livingEntityPatch -> inForm(livingEntityPatch, ModDriveFormsRM.LIGHT), true)
    );
    public static final DeferredConditional DARK_FORM_STYLE = CONDITIONALS.registerConditional("dark_form_style", () ->
            ProviderConditional.createCustom(RMStyle.DARK_FORM, livingEntityPatch -> inForm(livingEntityPatch, ModDriveFormsRM.DARK), true)
    );
    public static final DeferredConditional RAGE_FORM_STYLE = CONDITIONALS.registerConditional("rage_form_style", () ->
            ProviderConditional.createCustom(RMStyle.RAGE_FORM, EpicRMConditionals::rageActive, true)
    );

    public static final DeferredConditional XEPHIRO_STYLE = CONDITIONALS.registerConditional("xephiro_style", () ->
            ProviderConditional.createCustom(RMStyle.XEPHIRO_SINGLE, livingEntityPatch -> styleActive(livingEntityPatch, ModFightingStylesRM.XEPHIRO), true)
    );






    public static final DeferredConditional FEVER_PITCH_STYLE =
            CONDITIONALS.registerConditional(
                    "fever_pitch_style",
                    () -> ProviderConditional.createCustom(
                            RMStyle.FEVER_PITCH,
                            livingEntityPatch ->
                                    inForm(
                                            livingEntityPatch,
                                            ModDriveFormsRM.FEVER_PITCH
                                    ),
                            true
                    )
            );

    public static final DeferredConditional CRITICAL_IMPACT_STYLE =
            CONDITIONALS.registerConditional(
                    "critical_impact_style",
                    () -> ProviderConditional.createCustom(
                            RMStyle.CRITICAL_IMPACT,
                            livingEntityPatch ->
                                    inForm(
                                            livingEntityPatch,
                                            ModDriveFormsRM.CRITICAL_IMPACT
                                    ),
                            true
                    )
            );

    public static final DeferredConditional SPELLWEAVER_STYLE =
            CONDITIONALS.registerConditional(
                    "spellweaver_style",
                    () -> ProviderConditional.createCustom(
                            RMStyle.SPELLWEAVER,
                            livingEntityPatch ->
                                    inForm(
                                            livingEntityPatch,
                                            ModDriveFormsRM.SPELLWEAVER
                                    ),
                            true
                    )
            );

    public static final DeferredConditional BLOODLUST_STYLE =
            CONDITIONALS.registerConditional(
                    "bloodlust_style",
                    () -> ProviderConditional.createCustom(
                            KKStyles.LIMIT_FORM,
                            livingEntityPatch ->
                                    inForm(
                                            livingEntityPatch,
                                            ModDriveFormsRM.BLOOSTLUST
                                    ),
                            true
                    )
            );
    

    public static final DeferredConditional EX_SOLDIER_STYLE =
            CONDITIONALS.registerConditional(
                    "ex_soldier_style",
                    () -> ProviderConditional.createCustom(
                            KKStyles.LIMIT_FORM,
                            livingEntityPatch ->
                                    inForm(
                                            livingEntityPatch,
                                            ModDriveFormsRM.EXSOLDIER
                                    ),
                            true
                    )
            );


    public static final DeferredConditional DIAMOND_DUST_STYLE = CONDITIONALS.registerConditional("diamond_dust_style", () ->
            ProviderConditional.createCustom(RMStyle.DIAMOND_DUST, patch -> inForm(patch, ModDriveFormsRM.DIAMOND_DUST)
                    && online.remind.remind.finishcommands.CommandStyleFinish.variant(playerOf(patch), "diamond_dust").equals("diamond_dust"), true));

    public static final DeferredConditional THUNDER_BOLT_STYLE = CONDITIONALS.registerConditional("thunder_bolt_style", () ->
            ProviderConditional.createCustom(RMStyle.THUNDER_BOLT, patch -> inForm(patch, ModDriveFormsRM.THUNDER_BOLT)
                    && online.remind.remind.finishcommands.CommandStyleFinish.variant(playerOf(patch), "thunder_bolt").equals("thunder_bolt"), true));

    public static final DeferredConditional FIRESTORM_STYLE = CONDITIONALS.registerConditional("firestorm_style", () ->
            ProviderConditional.createCustom(RMStyle.FIRESTORM, patch -> inForm(patch, ModDriveFormsRM.FIRESTORM)
                    && online.remind.remind.finishcommands.CommandStyleFinish.variant(playerOf(patch), "firestorm").equals("firestorm"), true));

    public static final DeferredConditional FIRESTORM_VENTUS_STYLE = CONDITIONALS.registerConditional("firestorm_ventus_style", () ->
            ProviderConditional.createCustom(RMStyle.FIRESTORM_VENTUS, patch -> inForm(patch, ModDriveFormsRM.FIRESTORM)
                    && online.remind.remind.finishcommands.CommandStyleFinish.variant(playerOf(patch), "firestorm").equals("firestorm_ventus"), true));

    public static final DeferredConditional FIRESTORM_AQUA_STYLE = CONDITIONALS.registerConditional("firestorm_aqua_style", () ->
            ProviderConditional.createCustom(RMStyle.FIRESTORM_AQUA, patch -> inForm(patch, ModDriveFormsRM.FIRESTORM)
                    && online.remind.remind.finishcommands.CommandStyleFinish.variant(playerOf(patch), "firestorm").equals("firestorm_aqua"), true));

    public static final DeferredConditional DIAMOND_DUST_TERRA_STYLE = CONDITIONALS.registerConditional("diamond_dust_terra_style", () ->
            ProviderConditional.createCustom(RMStyle.DIAMOND_DUST_TERRA, patch -> inForm(patch, ModDriveFormsRM.DIAMOND_DUST)
                    && online.remind.remind.finishcommands.CommandStyleFinish.variant(playerOf(patch), "diamond_dust").equals("diamond_dust_terra"), true));

    public static final DeferredConditional DIAMOND_DUST_VENTUS_STYLE = CONDITIONALS.registerConditional("diamond_dust_ventus_style", () ->
            ProviderConditional.createCustom(RMStyle.DIAMOND_DUST_VENTUS, patch -> inForm(patch, ModDriveFormsRM.DIAMOND_DUST)
                    && online.remind.remind.finishcommands.CommandStyleFinish.variant(playerOf(patch), "diamond_dust").equals("diamond_dust_ventus"), true));

    public static final DeferredConditional THUNDER_BOLT_TERRA_STYLE = CONDITIONALS.registerConditional("thunder_bolt_terra_style", () ->
            ProviderConditional.createCustom(RMStyle.THUNDER_BOLT_TERRA, patch -> inForm(patch, ModDriveFormsRM.THUNDER_BOLT)
                    && online.remind.remind.finishcommands.CommandStyleFinish.variant(playerOf(patch), "thunder_bolt").equals("thunder_bolt_terra"), true));

    public static final DeferredConditional THUNDER_BOLT_AQUA_STYLE = CONDITIONALS.registerConditional("thunder_bolt_aqua_style", () ->
            ProviderConditional.createCustom(RMStyle.THUNDER_BOLT_AQUA, patch -> inForm(patch, ModDriveFormsRM.THUNDER_BOLT)
                    && online.remind.remind.finishcommands.CommandStyleFinish.variant(playerOf(patch), "thunder_bolt").equals("thunder_bolt_aqua"), true));

    public static final DeferredConditional DARK_IMPULSE_STYLE = CONDITIONALS.registerConditional("dark_impulse_style", () ->
            ProviderConditional.createCustom(RMStyle.DARK_IMPULSE, patch -> inForm(patch, ModDriveFormsRM.DARK_IMPULSE), true));
}
