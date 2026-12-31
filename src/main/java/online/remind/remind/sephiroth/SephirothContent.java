package online.remind.remind.sephiroth;

import net.minecraft.core.Registry;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import online.kingdomkeys.kingdomkeys.KingdomKeys;
import online.kingdomkeys.kingdomkeys.reactioncommands.ReactionCommand;

@EventBusSubscriber(modid="kkremind")
public final class SephirothContent {
    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("kkremind",path); }
    static ResourceLocation voice(String name) {
        return ResourceLocation.fromNamespaceAndPath("kkremind_sephiroth", name);
    }
    static final SoundEvent DEFEAT = SoundEvent.createVariableRangeEvent(voice("da07"));
    static final ResourceLocation BLOCK = id("rc_sephiroth_block");
    static final ResourceKey<Registry<ReactionCommand>> COMMANDS = ResourceKey.createRegistryKey(
            ResourceLocation.fromNamespaceAndPath(KingdomKeys.MODID,"reactioncommands"));
    // NeoForge loads this subscriber while vanilla registries are frozen.
    // Create intrusive holders only inside the entity registry callback.
    public static EntityType<Sephiroth> BOSS;
    public static EntityType<ShadowFlare> ORB;

    @SubscribeEvent public static void register(RegisterEvent e) {
        e.register(Registries.SOUND_EVENT, voice("da07"), () -> DEFEAT);
        e.register(Registries.ENTITY_TYPE, helper -> {
            BOSS = EntityType.Builder.<Sephiroth>of(Sephiroth::new, MobCategory.MONSTER)
                    .sized(.86f,2.15f).clientTrackingRange(12).updateInterval(1).fireImmune()
                    .build("kkremind:sephiroth");
            helper.register(id("sephiroth"), BOSS);
            ORB = EntityType.Builder.<ShadowFlare>of(ShadowFlare::new, MobCategory.MISC)
                    .sized(.65f,.65f).clientTrackingRange(10).updateInterval(1).noSave()
                    .build("kkremind:shadow_flare_orb");
            helper.register(id("shadow_flare_orb"), ORB);
        });
        e.register(COMMANDS,BLOCK,Block::new);
    }
    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent e) {
        e.put(BOSS,Sephiroth.attributes().build());
    }
    public static final class Block extends ReactionCommand {
        public Block() { super(BLOCK,false,20,0x79ff81); }
        private Sephiroth source(Player p) {
            return p.level().getEntitiesOfClass(Sephiroth.class,p.getBoundingBox().inflate(48),s->s.window(p)).stream().findFirst().orElse(null);
        }
        @Override public boolean conditionsToAppear(Player p, LivingEntity target) { return source(p)!=null; }
        @Override public void onUse(Player p, LivingEntity target, LivingEntity lock) {
            if(p instanceof ServerPlayer sp) {
                Sephiroth s=source(sp);
                if(s!=null) s.parry(sp);
            }
        }
    }
}
