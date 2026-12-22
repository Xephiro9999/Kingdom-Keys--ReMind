package online.remind.remind.client.render.mob;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import online.remind.remind.entity.enemies.MalboroEntity;
import online.remind.remind.client.model.mob.PackEnemyModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public class MalboroRenderer extends GeoEntityRenderer<MalboroEntity> {
    public MalboroRenderer(EntityRendererProvider.Context context) {
        super(context, new PackEnemyModel<MalboroEntity>());
        this.shadowRadius = 2.295F;
        this.withScale(1.25F);
    }
    @Override protected float getDeathMaxRotation(MalboroEntity entity) { return 0.0F; }
}
