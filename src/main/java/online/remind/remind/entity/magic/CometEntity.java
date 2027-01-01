package online.remind.remind.entity.magic;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import online.kingdomkeys.kingdomkeys.damagesource.KKDamageTypes;
import online.kingdomkeys.kingdomkeys.data.WorldData;
import online.kingdomkeys.kingdomkeys.lib.DamageCalculation;
import online.kingdomkeys.kingdomkeys.lib.Party;
import online.kingdomkeys.kingdomkeys.util.Utils;
import online.remind.remind.entity.ModEntitiesRM;
import org.joml.Vector3f;

import java.util.List;

public class CometEntity extends ThrowableProjectile {
        int maxTicks = 200, radius = 5;
        float dmgMult = 1;
        int index = 0;
        boolean meteor;


        public CometEntity(EntityType<? extends ThrowableProjectile> type, Level world) {
                super(type, world);
                this.blocksBuilding = true;
        }

        public CometEntity(Level world) {
                super(ModEntitiesRM.TYPE_COMET.get(), world);
                this.blocksBuilding = true;
        }

        public CometEntity(Level world, LivingEntity player, float dmgMult, int radius, int index, double x, double y, double z, boolean meteor) {
                super(ModEntitiesRM.TYPE_COMET.get(), player, world);
                this.dmgMult = dmgMult;
                this.radius = radius;
                this.index = index;
                this.meteor = meteor;
                this.setPos(x,y,z);
        }

        @Override
        protected double getDefaultGravity() {
                return 0;
        }

        @Override
        public void tick() {
                if (this.tickCount > maxTicks) {
                        this.remove(RemovalReason.KILLED);
                        return;
                }

                //world.addParticle(ParticleTypes.ENTITY_EFFECT, getPosX(), getPosY(), getPosZ(), 1, 1, 0);
                if(tickCount > 2)
                        level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);

                if(meteor)
                        this.setDeltaMovement(this.getDeltaMovement().add(0, -0.5, 0));

                super.tick();
        }

        @Override
        protected void onHit(HitResult hit) {
                if (!(level() instanceof ServerLevel server) || isRemoved() || getOwner() == null) return;

                LivingEntity direct = null;
                if (hit instanceof EntityHitResult contact) {
                        if (!(contact.getEntity() instanceof LivingEntity target) || target == getOwner()) return;
                        Party party = WorldData.get(server.getServer()).getPartyFromMember(getOwner().getUUID());
                        if (party != null && !party.getFriendlyFire() && party.getMember(target.getUUID()) != null) return;
                        direct = target;
                } else if (!(hit instanceof BlockHitResult)) {
                        return;
                }

                // ThrowableProjectile reports contact before it advances to the end of the tick.
                Vec3 point = hit.getLocation();
                setPos(point);
                int blastRadius = direct == null ? 5 : radius;
                if (getOwner() instanceof Player caster) {
                        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class,
                                new AABB(point, point).inflate(blastRadius),
                                e -> e != caster && e.isAlive() && !e.isSpectator());
                        // Projectile collision uses an expanded target box. Keep the confirmed contact
                        // even at the edge, and apply the same ally rules to direct and nearby targets.
                        if (direct != null && direct.isAlive() && !direct.isSpectator() && !targets.contains(direct)) {
                                targets.add(direct);
                        }
                        float damage = DamageCalculation.getMagicDamage(caster) * dmgMult / (direct == null ? 16F : 8F);
                        for (LivingEntity enemy : Utils.removeAllies(caster, targets)) {
                                if (enemy == caster || (direct != null && !Utils.isHostile(enemy)
                                        && !(enemy instanceof Slime) && !(enemy instanceof EnderMan))) continue;
                                if (enemy.hurt(KKDamageTypes.getElementalDamage(KKDamageTypes.DARKNESS, this, caster), damage)) {
                                        enemy.invulnerableTime = 0;
                                }
                        }
                }
                explode(server, point, blastRadius);
                remove(RemovalReason.KILLED);
        }

        private void explode(ServerLevel server, Vec3 point, int range) {
                server.sendParticles(ParticleTypes.EXPLOSION, point.x, point.y, point.z, 1, 0, 0, 0, 0);
                server.playSound(null, point.x, point.y, point.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1F, 1F);
                var stone = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
                var dust = new DustParticleOptions(new Vector3f(.45F, .45F, .45F), 6F);
                for (int t = 1; t < 360; t += 20) {
                        double ring = range * Math.sin(Math.toRadians(t));
                        double y = point.y + range * Math.cos(Math.toRadians(t));
                        for (int s = 1; s < 360; s += 20) {
                                double x = point.x + ring * Math.cos(Math.toRadians(s));
                                double z = point.z + ring * Math.sin(Math.toRadians(s));
                                server.sendParticles(ParticleTypes.FLAME, x, y, z, 1, 0, 0, 0, 0);
                                server.sendParticles(stone, x, y, z, 1, 0, 0, 0, 0);
                                server.sendParticles(dust, x, y, z, 1, 0, 0, 0, 0);
                        }
                }
        }

        public int getMaxTicks() {
                return maxTicks;
        }

        public void setMaxTicks(int maxTicks) {
                this.maxTicks = maxTicks;
        }



        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {

        }
}

