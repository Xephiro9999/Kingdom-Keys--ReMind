package online.remind.remind.effect;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import online.remind.remind.KingdomKeysReMind;

/** One effect; amplifier 0/1/2 selects Sleep/Sleepra/Sleepga. */
public final class SleepEffect extends MobEffect {
    public SleepEffect(MobEffectCategory category, int color) {
        super(category, color);
        // Vanilla removes this modifier automatically when the effect ends.
        addAttributeModifier(
                Attributes.MOVEMENT_SPEED,
                ResourceLocation.fromNamespaceAndPath(KingdomKeysReMind.MODID, "sleep_movement"),
                -1.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
    }
}
