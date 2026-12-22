package online.remind.remind.client.render.mob;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import online.remind.remind.entity.enemies.BehemothEntity;
import online.remind.remind.client.model.mob.PackEnemyModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public class BehemothRenderer extends GeoEntityRenderer<BehemothEntity> {
    public BehemothRenderer(EntityRendererProvider.Context context) {
        super(context, new PackEnemyModel<BehemothEntity>());
        this.shadowRadius = 2.610F;
        this.withScale(2.0F);
    }
    @Override protected float getDeathMaxRotation(BehemothEntity entity) { return 0.0F; }
}
