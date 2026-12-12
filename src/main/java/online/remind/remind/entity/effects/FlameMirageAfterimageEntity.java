package online.remind.remind.entity.effects;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.Level;
import online.remind.remind.entity.ModEntitiesRM;

public final class FlameMirageAfterimageEntity extends Entity {
    public static final int LIFETIME = 10;
    private static final EntityDataAccessor<CompoundTag> SNAPSHOT =
            SynchedEntityData.defineId(FlameMirageAfterimageEntity.class, EntityDataSerializers.COMPOUND_TAG);

    public FlameMirageAfterimageEntity(EntityType<? extends FlameMirageAfterimageEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SNAPSHOT, new CompoundTag());
    }

    public static FlameMirageAfterimageEntity capture(ServerPlayer player, ServerLevel level) {
        FlameMirageAfterimageEntity image = new FlameMirageAfterimageEntity(
                ModEntitiesRM.TYPE_FLAME_MIRAGE_AFTERIMAGE.get(), level);
        CompoundTag data = new CompoundTag();
        data.putUUID("Owner", player.getUUID());
        data.putFloat("BodyYaw", player.yBodyRot);
        data.putFloat("HeadYaw", player.yHeadRot);
        data.putFloat("Pitch", player.getXRot());
        data.putFloat("Walk", player.walkAnimation.position());
        data.putFloat("Speed", player.walkAnimation.speed());
        data.putFloat("Swing", player.getAttackAnim(1.0F));
        data.putBoolean("Crouch", player.isCrouching());
        data.putBoolean("LeftHand", player.getMainArm() == HumanoidArm.LEFT);
        image.entityData.set(SNAPSHOT, data);
        image.setPos(player.getX(), player.getY(), player.getZ());
        return image;
    }

    public CompoundTag snapshot() { return entityData.get(SNAPSHOT); }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (tickCount >= LIFETIME) {
                server.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.9, getZ(),
                        16, 0.25, 0.5, 0.25, 0.025);
                discard();
            }
        }
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
