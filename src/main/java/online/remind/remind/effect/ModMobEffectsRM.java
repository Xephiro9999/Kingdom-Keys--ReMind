package online.remind.remind.effect;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredRegister;
import online.remind.remind.KingdomKeysReMind;
import org.codehaus.plexus.util.cli.shell.Shell;

public class ModMobEffectsRM {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, KingdomKeysReMind.MODID);

    public static final Holder<MobEffect>
            HASTE_RM = MOB_EFFECTS.register("haste_rm", () -> new HasteEffect(MobEffectCategory.BENEFICIAL, 0xFFFFFF)),
            SLOW_RM = MOB_EFFECTS.register("slow_rm", () -> new SlowEffect(MobEffectCategory.HARMFUL, 0xFFFFFF)),
            BERSERK = MOB_EFFECTS.register("berserk", () -> new BerserkEffect(MobEffectCategory.BENEFICIAL, 0xFFFFFF)),
            SILENCE = MOB_EFFECTS.register("silence", () -> new SilenceEffect(MobEffectCategory.HARMFUL, 0xFFFFFF)),
            AUTO_LIFE = MOB_EFFECTS.register("auto_life", () -> new AutoLifeEffect(MobEffectCategory.BENEFICIAL, 0xFFFFFF)),
            REGEN = MOB_EFFECTS.register("regen", () -> new RegenEffect(MobEffectCategory.BENEFICIAL, 0xFFFFFF)),
            STONE = MOB_EFFECTS.register("stone", () -> new StoneEffect(MobEffectCategory.HARMFUL, 0xFFFFFF)),
            CONFUSE = MOB_EFFECTS.register("confuse", () -> new ConfuseEffect(MobEffectCategory.HARMFUL, 0xFFFFFF)),
            DOOM = MOB_EFFECTS.register("doom", () -> new DoomEffect(MobEffectCategory.HARMFUL, 0xFFFFFF)),
            PROTECT = MOB_EFFECTS.register("protect", () -> new ProtectEffect(MobEffectCategory.BENEFICIAL, 0xFFFFFF)),
            SHELL = MOB_EFFECTS.register("shell", () -> new ShellEffect(MobEffectCategory.BENEFICIAL, 0xFFFFFF)),
            FROG = MOB_EFFECTS.register("frog", () -> new FrogEffect(MobEffectCategory.HARMFUL, 0x659B38)),
            SLEEP = MOB_EFFECTS.register("sleep", () -> new SleepEffect(MobEffectCategory.HARMFUL, 0xA598E8)),



            // Technical Effects, not to be used as potions or given.

            BLITZ_CHAIN = MOB_EFFECTS.register("blitz_chain", () -> new BlitzChainEffect(MobEffectCategory.NEUTRAL, 0xFFFFFF)),
            SONIC_BLADE_CHAIN = MOB_EFFECTS.register("sonic_blade_chain", () -> new BlitzChainEffect(MobEffectCategory.NEUTRAL, 0xFFFFFF)),
            CHAOS_BLADE_CHAIN = MOB_EFFECTS.register("chaos_blade_chain", () -> new BlitzChainEffect(MobEffectCategory.NEUTRAL, 0xFFFFFF)),
            SLOT_EDGE_CHAIN = MOB_EFFECTS.register("slot_edge_chain", () -> new SlotEdgeChainEffect(MobEffectCategory.NEUTRAL, 0xFFFFFF)),
            RM_ANIMATION_LOCK = MOB_EFFECTS.register("rm_animation_lock", () -> new HiddenBeneficialEffect(0x000000)),



            EXCEED = MOB_EFFECTS.register("exceed", () -> new ExceedEffect(MobEffectCategory.BENEFICIAL, 0xFF9900)),
            EXCEED_WINDOW = MOB_EFFECTS.register("exceed_window", () -> new ExceedEffect(MobEffectCategory.BENEFICIAL, 0xFF9900)),
            TRIGGER_WINDOW = MOB_EFFECTS.register("trigger_window", () -> new HiddenBeneficialEffect(0xFF9900));
}
