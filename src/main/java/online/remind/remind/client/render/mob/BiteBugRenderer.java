package online.remind.remind.client.render.mob;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import online.remind.remind.entity.enemies.BiteBugEntity;
import online.remind.remind.client.model.mob.PackEnemyModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public class BiteBugRenderer extends GeoEntityRenderer<BiteBugEntity> {
    public BiteBugRenderer(EntityRendererProvider.Context context) {
        super(context, new PackEnemyModel<BiteBugEntity>());
        this.shadowRadius = 0.450F;
        this.withScale(0.75F);
        
    }
    @Override protected float getDeathMaxRotation(BiteBugEntity entity) { return 0.0F; }
}
