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
            .addComboAttacks(KKAnimations.DAYS_ROXAS_DUAL_AUTO1, KKAnimations.DAYS_ROXAS_DUAL_AUTO2, KKAnimations.DAYS_ROXAS_DUAL_AUTO3,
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


}
