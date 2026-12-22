package online.remind.remind.entity;

import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

@EventBusSubscriber(modid="kkremind",bus=EventBusSubscriber.Bus.MOD)
public final class IronGiantSpawns {
    @SubscribeEvent public static void register(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntitiesRM.TYPE_IRON_GIANT.get(),SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type,world,reason,pos,random)-> {
                    if(reason!=MobSpawnType.NATURAL && reason!=MobSpawnType.CHUNK_GENERATION) return true;
                    return world.getLevel().isNight() && world.canSeeSky(pos)
                            && Monster.checkMonsterSpawnRules(type,world,reason,pos,random);
                },RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
