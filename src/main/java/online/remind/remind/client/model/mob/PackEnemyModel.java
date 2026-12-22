package online.remind.remind.client.model.mob;

import net.minecraft.resources.ResourceLocation;

import online.remind.remind.entity.enemies.PackEnemyEntity;
import software.bernie.geckolib.model.GeoModel;

public final class PackEnemyModel<T extends PackEnemyEntity> extends GeoModel<T> {
    @Override
    public ResourceLocation getModelResource(T entity) {
        return ResourceLocation.fromNamespaceAndPath("kkremind", "geo/entity/" + entity.kind().id + ".geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(T entity) {
        String id = entity.kind().id;
        return ResourceLocation.fromNamespaceAndPath("kkremind", "textures/entity/" + id + "/" + id + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(T entity) {
        return ResourceLocation.fromNamespaceAndPath("kkremind", "animations/entity/" + entity.kind().id + ".animation.json");
    }
}
