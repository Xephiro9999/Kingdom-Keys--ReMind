package online.remind.remind.handler;

import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.effect.ModMobEffectsRM;
import online.remind.remind.effect.ShellEffect;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class ShellHealingHandler {
    private ShellHealingHandler() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingHeal(LivingHealEvent event) {
        if (event.getEntity().level().isClientSide()) return;

        MobEffectInstance shell = event.getEntity().getEffect(ModMobEffectsRM.SHELL);
        if (shell == null) return;

        float amount = event.getAmount();
        if (amount <= 0.0F) return;

        float reduction = ShellEffect.getDamageReduction(shell.getAmplifier()) + 0.1F;
        event.setAmount(Math.max(0.0F, amount * (1.0F - reduction)));
    }
}
