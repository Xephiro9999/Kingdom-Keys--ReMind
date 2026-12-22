package online.remind.remind.entity;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import online.remind.remind.KingdomKeysReMind;
import online.remind.remind.entity.enemies.*;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class EnemySpawnRulesRM {
    private EnemySpawnRulesRM() {}

    private static final int MALBORO_CHANCE = 75;
    private static final int BEHEMOTH_CHANCE = 25;
    private static final int MALBORO_SPACING = 64;
    private static final int BEHEMOTH_SPACING = 256;
    private static final int COEURL_SPACING = 16;

    @SubscribeEvent
    public static void register(RegisterSpawnPlacementsEvent event) {
        registerOne(event, ModEntitiesRM.TYPE_BITE_BUG.get());
        registerOne(event, ModEntitiesRM.TYPE_TOUCH_ME.get());
        registerOne(event, ModEntitiesRM.TYPE_COEURL.get());
        registerOne(event, ModEntitiesRM.TYPE_AHRIMAN.get());
        registerOne(event, ModEntitiesRM.TYPE_MALBORO.get());
        registerOne(event, ModEntitiesRM.TYPE_BEHEMOTH.get());
    }

    private static <T extends Monster> void registerOne(
            RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                EnemySpawnRulesRM::allowed, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static boolean allowed(EntityType<? extends Monster> type, ServerLevelAccessor world,
                                   MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) return true;
        if (world.getDifficulty() == Difficulty.PEACEFUL) return false;
        var biome = world.getBiome(pos);
        var ground = world.getBlockState(pos.below());
        if (biome.is(Biomes.DEEP_DARK) || ground.is(BlockTags.LEAVES)) return false;

        // Ignore leaves when distinguishing the surface from caves.
        boolean surface = pos.getY() >= world.getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        if (type == ModEntitiesRM.TYPE_AHRIMAN.get()) {
            if (world.getLevel().dimension() == Level.OVERWORLD) {
                if (surface && !biome.is(Biomes.DARK_FOREST)) return false;
                if (surface && !world.getLevel().isNight()) return false;
                if (!Monster.isDarkEnoughToSpawn(world, pos, random)) return false;
            }
            return flightSpace(world, pos);
        }
        if (type == ModEntitiesRM.TYPE_BITE_BUG.get()) {
            return surface && ground.is(Blocks.GRASS_BLOCK) && flightSpace(world, pos);
        }
        if (type == ModEntitiesRM.TYPE_TOUCH_ME.get()) {
            if (!surface && !biome.is(Biomes.LUSH_CAVES)) return false;
            if (ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.MOSS_BLOCK)
                    || ground.is(Blocks.MUD) || ground.is(Blocks.MUDDY_MANGROVE_ROOTS)) return true;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3,-2,-3),pos.offset(3,1,3))) {
                if (!world.hasChunkAt(p)) continue;
                if (world.getFluidState(p).is(FluidTags.WATER)
                        || world.getBlockState(p).is(BlockTags.FLOWERS)
                        || world.getBlockState(p).is(Blocks.SHORT_GRASS)
                        || world.getBlockState(p).is(Blocks.TALL_GRASS)) return true;
            }
            return false;
        }
        if (type == ModEntitiesRM.TYPE_COEURL.get()) {
            return surface && (ground.is(BlockTags.DIRT) || ground.is(BlockTags.TERRACOTTA)
                    || ground.is(Blocks.RED_SAND));
        }
        if (type == ModEntitiesRM.TYPE_MALBORO.get()) {
            return (surface || biome.is(Biomes.LUSH_CAVES))
                    && random.nextInt(100) < MALBORO_CHANCE
                    && room(world, pos, type);
        }
        return type == ModEntitiesRM.TYPE_BEHEMOTH.get()
                && surface && world.canSeeSky(pos)
                && random.nextInt(100) < BEHEMOTH_CHANCE
                && room(world, pos, type) && arena(world,pos);
    }

    private static boolean flightSpace(ServerLevelAccessor w, BlockPos p) {
        return w.isEmptyBlock(p) && w.isEmptyBlock(p.above()) && w.isEmptyBlock(p.above(2));
    }

    private static boolean room(ServerLevelAccessor w, BlockPos p, EntityType<?> type) {
        double r = type.getWidth()/2.0;
        double x = p.getX()+.5, y = p.getY(), z = p.getZ()+.5;
        AABB box = new AABB(x-r,y,z-r,x+r,y+type.getHeight(),z+r);
        return w.noCollision(box) && !w.containsAnyLiquid(box);
    }

    // Sample both comet layouts used by Ecliptic Meteor, seven blocks from spawn.
    private static boolean arena(ServerLevelAccessor w, BlockPos origin) {
        for (int i=0; i<8; i++) {
            double angle = i * Math.PI / 4;
            int dx = (int)Math.round(7*Math.cos(angle));
            int dz = (int)Math.round(7*Math.sin(angle));
            BlockPos p = origin.offset(dx,0,dz);
            if (!w.hasChunkAt(p)) return false;
            int height = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.getX(),p.getZ());
            if (Math.abs(height-origin.getY())>1) return false;
            BlockPos feet = new BlockPos(p.getX(),height,p.getZ());
            if (!w.getBlockState(feet.below()).isFaceSturdy(w,feet.below(),Direction.UP)) return false;
            int clear = 0;
            for (int x=-1;x<=1;x++) for (int z=-1;z<=1;z++) {
                BlockPos column = feet.offset(x,0,z);
                if (!w.hasChunkAt(column)) return false;
                if (flightSpace(w,column)) clear++;
            }
            if (clear<6) return false;
        }
        return true;
    }

    // FinalizeSpawnEvent uses the game bus. Group data travels only with this spawn attempt.
    @EventBusSubscriber(modid = KingdomKeysReMind.MODID, bus = EventBusSubscriber.Bus.GAME)
    public static final class Spacing {
        private record Pair(UUID first) implements SpawnGroupData {}

        @SubscribeEvent
        public static void onSpawn(FinalizeSpawnEvent event) {
            if (event.getSpawnType()!=MobSpawnType.NATURAL
                    && event.getSpawnType()!=MobSpawnType.CHUNK_GENERATION) return;
            Mob mob = event.getEntity();
            int radius;
            if (mob instanceof CoeurlEntity) radius = COEURL_SPACING;
            else if (mob instanceof MalboroEntity) radius = MALBORO_SPACING;
            else if (mob instanceof BehemothEntity) radius = BEHEMOTH_SPACING;
            else return;

            UUID mate = event.getSpawnData() instanceof Pair pair ? pair.first() : null;
            var others = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(radius),
                    other -> other != mob && other.isAlive() && other.getType()==mob.getType()
                            && !other.getUUID().equals(mate) && other.distanceToSqr(mob)<radius*radius);
            if (!others.isEmpty()) {
                event.setSpawnCancelled(true);
            } else if (mob instanceof CoeurlEntity && event.getSpawnData()==null) {
                event.setSpawnData(new Pair(mob.getUUID()));
            }
        }
    }
}
