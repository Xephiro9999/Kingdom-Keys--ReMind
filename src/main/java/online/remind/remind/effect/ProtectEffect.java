
package online.remind.remind.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class ProtectEffect extends MobEffect {

    public ProtectEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    public static double getDefenseBonus(int amplifier) {
        return switch (Math.max(0, amplifier)) {
            case 0 -> 15; // Protect
            case 1 -> 30; // Protectra
            default -> 45; // Protectga+
        };
    }
}
