package online.remind.remind.handler;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

final class StatusDamage {
    private StatusDamage() {}

    static LivingEntity attacker(DamageSource source) {
        if (source.getEntity() instanceof LivingEntity owner) {
            return owner;
        }
        return source.getDirectEntity() instanceof LivingEntity direct ? direct : null;
    }
}
