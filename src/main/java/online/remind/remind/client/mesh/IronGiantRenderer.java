package online.remind.remind.client.mesh;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import online.remind.remind.entity.enemies.IronGiantEntity;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Retains the existing ModEntitiesRM registration and bypasses RigidMesh. */
public final class IronGiantRenderer extends GeoEntityRenderer<IronGiantEntity> {
    public IronGiantRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 1.45F;
    }

    @Override protected float getDeathMaxRotation(IronGiantEntity entity) {
        return 0.0F;
    }

    private static final class Model extends GeoModel<IronGiantEntity> {
        private static final ResourceLocation MODEL = asset("geo/entity/iron_giant.geo.json");
        private static final ResourceLocation TEXTURE = asset("textures/entity/iron_giant/iron_giant.png");
        private static final ResourceLocation ANIMATIONS = asset("animations/entity/iron_giant.animation.json");

        private static ResourceLocation asset(String path) {
            return ResourceLocation.fromNamespaceAndPath("kkremind", path);
        }
        @Override public ResourceLocation getModelResource(IronGiantEntity entity) { return MODEL; }
        @Override public ResourceLocation getTextureResource(IronGiantEntity entity) { return TEXTURE; }
        @Override public ResourceLocation getAnimationResource(IronGiantEntity entity) { return ANIMATIONS; }
    }
}
