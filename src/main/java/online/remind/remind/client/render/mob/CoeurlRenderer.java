package online.remind.remind.client.render.mob;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import online.remind.remind.entity.enemies.CoeurlEntity;
import online.remind.remind.client.model.mob.PackEnemyModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public class CoeurlRenderer extends GeoEntityRenderer<CoeurlEntity> {
    public CoeurlRenderer(EntityRendererProvider.Context context) {
        super(context, new PackEnemyModel<CoeurlEntity>());
        this.shadowRadius = 0.742F;
        
    }
    @Override protected float getDeathMaxRotation(CoeurlEntity entity) { return 0.0F; }
}
