package online.remind.remind.client.render.mob;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import online.remind.remind.entity.enemies.AhrimanEntity;
import online.remind.remind.client.model.mob.PackEnemyModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public class AhrimanRenderer extends GeoEntityRenderer<AhrimanEntity> {
    public AhrimanRenderer(EntityRendererProvider.Context context) {
        super(context, new PackEnemyModel<AhrimanEntity>());
        this.shadowRadius = 0.517F;
        
    }
    @Override protected float getDeathMaxRotation(AhrimanEntity entity) { return 0.0F; }
}
