package online.remind.remind.integration.epicfight.init;

import java.util.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import online.remind.remind.finishcommands.DarkHandBounds;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

final class DarkHand extends MultiOBBCollider {
    DarkHand() { super(3,.4,.4,.4,0,0,0); }
    @Override public DarkHand deepCopy() { return new DarkHand(); }

    @Override public List<Entity> updateAndSelectCollideEntity(LivingEntityPatch<?> patch, AttackAnimation animation,
            float prev,float now,Joint joint,float speed) {
        var p=patch.getOriginal();
        var dir=Vec3.directionFromRotation(0,p.yBodyRot);
        Set<Entity> hits=new LinkedHashSet<>();
        var nearby=p.level().getEntities(p,p.getBoundingBox().inflate(5),e->e.isAlive() && e.isPickable()
                && !e.isSpectator() && !p.isAlliedTo(e) && p.hasLineOfSight(e));
        for(int f=Math.max(13,(int)Math.floor(prev*30)); f<=Math.min(32,(int)Math.ceil(now*30)); f++) {
            var boxes=DarkHandBounds.at(false,f,p.position(),dir);
            for(var e:nearby) if (DarkHandBounds.intersects(boxes,e.getBoundingBox())) hits.add(e);
        }
        return new ArrayList<>(hits);
    }
}
