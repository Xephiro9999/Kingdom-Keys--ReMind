package online.remind.remind.handler;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import online.kingdomkeys.kingdomkeys.api.event.MagicSpellCastEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.effect.ModMobEffectsRM;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID)
public final class FrogHandler {
    private static final EntityDimensions FROG_SIZE =
            EntityDimensions.scalable(0.5F, 0.5F).withEyeHeight(0.35F);
    private static final float MELEE_MULTIPLIER = 0.10F;

    // Integrated server and client tick on different threads.
    private static final Set<LivingEntity> CLIENT_FROGS =
            Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<LivingEntity> SERVER_FROGS =
            Collections.newSetFromMap(new WeakHashMap<>());

    private FrogHandler() {}

    public static boolean isFrog(LivingEntity entity) {
        return entity != null && entity.hasEffect(ModMobEffectsRM.FROG);
    }

    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        // Size also fires from the Entity constructor before effects are initialized.
        if (event.getEntity() instanceof LivingEntity living
                && living.isAddedToLevel()
                && event.getPose() != Pose.SLEEPING
                && isFrog(living)) {
            event.setNewSize(FROG_SIZE);
        }
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living)) return;
        Set<LivingEntity> active = living.level().isClientSide()
                ? CLIENT_FROGS : SERVER_FROGS;
        // Refresh on application/removal, not on every tick.
        boolean changed = isFrog(living) ? active.add(living) : active.remove(living);
        if (changed) living.refreshDimensions();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMagicCast(MagicSpellCastEvent event) {
        if (isFrog(event.getCaster())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide()) return;

        float damage = event.getNewDamage();

        if (!Float.isFinite(damage) || damage <= 0.0F) return;

        LivingEntity attacker = null;

        if (event.getSource().getEntity() instanceof LivingEntity living) {
            attacker = living;
        } else if (event.getSource().getDirectEntity() instanceof LivingEntity living) {
            attacker = living;
        }

        // Frog outgoing damage: -90%
        if (attacker != null && isFrog(attacker)) {
            damage *= 0.10F;
        }

        // Frog incoming damage: +50%
        if (isFrog(event.getEntity())) {
            damage *= 1.50F;
        }

        event.setNewDamage(damage);
    }
}
