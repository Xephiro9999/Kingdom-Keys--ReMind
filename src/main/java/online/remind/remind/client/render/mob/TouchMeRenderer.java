package online.remind.remind.client.render.mob;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import online.remind.remind.entity.enemies.TouchMeEntity;
import online.remind.remind.client.model.mob.PackEnemyModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public class TouchMeRenderer extends GeoEntityRenderer<TouchMeEntity> {
    public TouchMeRenderer(EntityRendererProvider.Context context) {
        super(context, new PackEnemyModel<TouchMeEntity>());
        this.shadowRadius = 0.427F;
        this.withScale(0.5F);
        
    }
    @Override protected float getDeathMaxRotation(TouchMeEntity entity) { return 0.0F; }
}
