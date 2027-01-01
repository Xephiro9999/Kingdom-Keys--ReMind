package online.remind.remind.integration.epicfight.init;

import online.kingdomkeys.kingdomkeys.KingdomKeys;
import online.kingdomkeys.kingdomkeys.integration.epicfight.init.KKAnimations;
import online.kingdomkeys.kingdomkeys.integration.epicfight.skills.KKSkills;
import online.remind.remind.KingdomKeysReMind;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.deferred.MovesetRegister;
import yesman.epicfight.registry.deferred.holders.DeferredMoveset;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

public class EpicRMMovesets {
    public static final MovesetRegister MOVESETS = MovesetRegister.create(KingdomKeysReMind.MODID);

    public static final DeferredMoveset RAGE_FORM_MOVESET = MOVESETS.registerMoveset("rage_form", () -> Moveset.builder()
            .addComboAttacks(RageAnimations.A1, RageAnimations.A2, RageAnimations.A3, RageAnimations.A4,
                    RageAnimations.F3, RageAnimations.A1, RageAnimations.AIR1)
            .addLivingMotionModifier(LivingMotions.IDLE, RageAnimations.IDLE)
            .addLivingMotionModifier(LivingMotions.WALK, RageAnimations.WALK)
            .addLivingMotionModifier(LivingMotions.RUN, RageAnimations.RUN)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT)
            .addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT)
            .addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));

    public static final DeferredMoveset GUNBLADE = MOVESETS.registerMoveset("gunblade", () -> Moveset.builder()
            .addComboAttacks(GunbladeAnimations.AUTO1, GunbladeAnimations.AUTO2, GunbladeAnimations.AUTO3,
                    GunbladeAnimations.FINISHER, Animations.SWORD_DASH, GunbladeAnimations.BEAT_FANG)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.IDLE, GunbladeAnimations.IDLE)
            .addLivingMotionModifier(LivingMotions.WALK, GunbladeAnimations.WALK)
            .addLivingMotionModifier(LivingMotions.RUN, GunbladeAnimations.RUN)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));




    public static final DeferredMoveset TWILIGHT_FORM_MOVESET = MOVESETS.registerMoveset("twilight_form", () -> Moveset.builder()
            .addComboAttacks(twilightAttack(1), twilightAttack(2), twilightAttack(3),
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.IDLE, KKAnimations.KH2_ROXAS_DUAL_IDLE)
            .addLivingMotionModifier(LivingMotions.RUN, Animations.BIPED_RUN_DUAL)
            .addLivingMotionModifier(LivingMotions.WALK, KKAnimations.KH2_ROXAS_DUAL_WALK)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));


    public static final DeferredMoveset LIGHT_FORM_MOVESET = MOVESETS.registerMoveset("light_form", () -> Moveset.builder()
            .addComboAttacks(KKAnimations.SORA_AUTO1, KKAnimations.SORA_AUTO2, KKAnimations.SORA_AUTO3, KKAnimations.SORA_FINISHER1,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, KKAnimations.ROXAS_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, KKAnimations.ROXAS_RUN)
            .addLivingMotionModifier(LivingMotions.IDLE, KKAnimations.SORA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));


    public static final DeferredMoveset DARK_FORM_MOVESET = MOVESETS.registerMoveset("dark_form", () -> Moveset.builder()
            .addComboAttacks(KKAnimations.SORA_AUTO1, KKAnimations.SORA_AUTO2, KKAnimations.SORA_AUTO3, KKAnimations.SORA_FINISHER1,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, KKAnimations.ROXAS_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, KKAnimations.ROXAS_RUN)
            .addLivingMotionModifier(LivingMotions.IDLE, KKAnimations.SORA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));

    public static final DeferredMoveset  XEPHIRO_1HAND_MOVESET = MOVESETS.registerMoveset("xephiro_1hand", () -> Moveset.builder()
            .addComboAttacks(Animations.GREATSWORD_AUTO1, Animations.GREATSWORD_AUTO2, Animations.TACHI_AUTO1, KKAnimations.SORA_FINISHER1, KKAnimations.SORA_AUTO3,
                    Animations.SWORD_DUAL_DASH,  Animations.GREATSWORD_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, Animations.BIPED_RUN_SPEAR)
            .addLivingMotionModifier(LivingMotions.WALK, Animations.BIPED_WALK_SPEAR)
            .addLivingMotionModifier(LivingMotions.IDLE, Animations.BIPED_HOLD_SPEAR)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));

    public static final DeferredMoveset  XEPHIRO_2HAND_MOVESET = MOVESETS.registerMoveset("xephiro_2hand", () -> Moveset.builder()
            .addComboAttacks(Animations.SWORD_DUAL_AUTO1, KKAnimations.VALOR_AUTO1, KKAnimations.VALOR_AUTO2, KKAnimations.VALOR_AUTO3,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.IDLE, KKAnimations.FINAL_FORM_IDLE)
            .addLivingMotionModifier(LivingMotions.RUN, KKAnimations.FINAL_FORM_IDLE)
            .addLivingMotionModifier(LivingMotions.WALK, KKAnimations.FINAL_FORM_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));


    public static final DeferredMoveset FEVER_PITCH_MOVESET = MOVESETS.registerMoveset("bbs_fever_pitch", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.FEVER_PITCH_1, CommandStyleAnimations.FEVER_PITCH_2, CommandStyleAnimations.FEVER_PITCH_3, CommandStyleAnimations.FEVER_PITCH_4, CommandStyleAnimations.FEVER_PITCH_5,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.VENTUS_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.VENTUS_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.VENTUS_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset EX_SOLDIER_MOVESET = MOVESETS.registerMoveset("ex_soldier", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.EX_CLEAVE, CommandStyleAnimations.EX_SECOND, CommandStyleAnimations.EX_RETURN,
                    CommandStyleAnimations.EX_CRUSH, CommandStyleAnimations.EX_SPRINT, CommandStyleAnimations.EX_AIR)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.GREATSWORD_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.EX_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.EX_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.EX_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.GREATSWORD_GUARD_HIT)
            .addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.GREATSWORD_GUARD_HIT)
            .addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.GREATSWORD_GUARD_BREAK));

    public static final DeferredMoveset DARK_IMPULSE_MOVESET = MOVESETS.registerMoveset("bbs_dark_impulse", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.DARK_IMPULSE_1, CommandStyleAnimations.DARK_IMPULSE_2, CommandStyleAnimations.DARK_IMPULSE_3, CommandStyleAnimations.DARK_IMPULSE_4, CommandStyleAnimations.DARK_IMPULSE_5,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.TERRA_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.TERRA_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.TERRA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset CRITICAL_IMPACT_MOVESET = MOVESETS.registerMoveset("bbs_critical_impact", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.CRITICAL_IMPACT_1, CommandStyleAnimations.CRITICAL_IMPACT_2, CommandStyleAnimations.CRITICAL_IMPACT_3, CommandStyleAnimations.CRITICAL_IMPACT_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.TERRA_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.TERRA_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.TERRA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset SPELLWEAVER_MOVESET = MOVESETS.registerMoveset("bbs_spellweaver", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.SPELLWEAVER_1, CommandStyleAnimations.SPELLWEAVER_2, CommandStyleAnimations.SPELLWEAVER_3, CommandStyleAnimations.SPELLWEAVER_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.AQUA_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.AQUA_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.AQUA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset DIAMOND_DUST_MOVESET = MOVESETS.registerMoveset("bbs_diamond_dust", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.DIAMOND_DUST_1, CommandStyleAnimations.DIAMOND_DUST_2, CommandStyleAnimations.DIAMOND_DUST_3, CommandStyleAnimations.DIAMOND_DUST_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.AQUA_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.AQUA_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.AQUA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset THUNDER_BOLT_MOVESET = MOVESETS.registerMoveset("bbs_thunder_bolt", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.THUNDER_BOLT_1, CommandStyleAnimations.THUNDER_BOLT_2, CommandStyleAnimations.THUNDER_BOLT_3, CommandStyleAnimations.THUNDER_BOLT_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.VENTUS_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.VENTUS_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.VENTUS_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset FIRESTORM_MOVESET = MOVESETS.registerMoveset("bbs_firestorm", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.FIRESTORM_1, CommandStyleAnimations.FIRESTORM_2, CommandStyleAnimations.FIRESTORM_3, CommandStyleAnimations.FIRESTORM_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.TERRA_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.TERRA_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.TERRA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset FIRESTORM_VENTUS_MOVESET = MOVESETS.registerMoveset("bbs_firestorm_ventus", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.FIRESTORM_VENTUS_1, CommandStyleAnimations.FIRESTORM_VENTUS_2, CommandStyleAnimations.FIRESTORM_VENTUS_3, CommandStyleAnimations.FIRESTORM_VENTUS_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.VENTUS_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.VENTUS_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.VENTUS_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset FIRESTORM_AQUA_MOVESET = MOVESETS.registerMoveset("bbs_firestorm_aqua", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.FIRESTORM_AQUA_1, CommandStyleAnimations.FIRESTORM_AQUA_2, CommandStyleAnimations.FIRESTORM_AQUA_3, CommandStyleAnimations.FIRESTORM_AQUA_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.AQUA_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.AQUA_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.AQUA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset DIAMOND_DUST_TERRA_MOVESET = MOVESETS.registerMoveset("bbs_diamond_dust_terra", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.DIAMOND_DUST_TERRA_1, CommandStyleAnimations.DIAMOND_DUST_TERRA_2, CommandStyleAnimations.DIAMOND_DUST_TERRA_3, CommandStyleAnimations.DIAMOND_DUST_TERRA_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.TERRA_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.TERRA_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.TERRA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset DIAMOND_DUST_VENTUS_MOVESET = MOVESETS.registerMoveset("bbs_diamond_dust_ventus", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.DIAMOND_DUST_VENTUS_1, CommandStyleAnimations.DIAMOND_DUST_VENTUS_2, CommandStyleAnimations.DIAMOND_DUST_VENTUS_3, CommandStyleAnimations.DIAMOND_DUST_VENTUS_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.VENTUS_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.VENTUS_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.VENTUS_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset THUNDER_BOLT_TERRA_MOVESET = MOVESETS.registerMoveset("bbs_thunder_bolt_terra", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.THUNDER_BOLT_TERRA_1, CommandStyleAnimations.THUNDER_BOLT_TERRA_2, CommandStyleAnimations.THUNDER_BOLT_TERRA_3, CommandStyleAnimations.THUNDER_BOLT_TERRA_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.TERRA_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.TERRA_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.TERRA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));
    public static final DeferredMoveset THUNDER_BOLT_AQUA_MOVESET = MOVESETS.registerMoveset("bbs_thunder_bolt_aqua", () -> Moveset.builder()
            .addComboAttacks(CommandStyleAnimations.THUNDER_BOLT_AQUA_1, CommandStyleAnimations.THUNDER_BOLT_AQUA_2, CommandStyleAnimations.THUNDER_BOLT_AQUA_3, CommandStyleAnimations.THUNDER_BOLT_AQUA_4,
                    Animations.SWORD_DUAL_DASH, Animations.SWORD_DUAL_AIR_SLASH)
            .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD)
            .addLivingMotionModifier(LivingMotions.RUN, CommandStyleAnimations.AQUA_RUN)
            .addLivingMotionModifier(LivingMotions.WALK, CommandStyleAnimations.AQUA_WALK)
            .addLivingMotionModifier(LivingMotions.IDLE, CommandStyleAnimations.AQUA_IDLE)
            .addMountAttacks(Animations.SWORD_MOUNT_ATTACK)
            .setPassiveSkill(KKSkills.comboExtender)
            .addGuardAnimations(GuardSkill.BlockType.GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.ADVANCED_GUARD, Animations.SWORD_DUAL_GUARD_HIT).addGuardAnimations(GuardSkill.BlockType.GUARD_BREAK, Animations.BIPED_COMMON_NEUTRALIZED));

    // Kingdom Keys 2.9.4a predates the Days-specific fields.
    @SuppressWarnings("unchecked")
    private static yesman.epicfight.api.animation.AnimationManager.AnimationAccessor<yesman.epicfight.api.animation.types.ComboAttackAnimation> twilightAttack(int step) {
        for (String prefix : new String[]{"DAYS_ROXAS_DUAL_AUTO", "DUAL_ROXAS_AUTO"}) {
            try {
                Object value = KKAnimations.class.getField(prefix + step).get(null);
                if (value != null) return (yesman.epicfight.api.animation.AnimationManager.AnimationAccessor<yesman.epicfight.api.animation.types.ComboAttackAnimation>) value;
            } catch (NoSuchFieldException ignored) {
                // Try the other supported naming scheme.
            } catch (IllegalAccessException ex) {
                throw new IllegalStateException(ex);
            }
        }
        throw new IllegalStateException("Missing dual Roxas attack " + step);
    }
}
