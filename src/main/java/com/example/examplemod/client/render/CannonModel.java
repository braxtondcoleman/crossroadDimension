package com.example.examplemod.client.render;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.cannon.CannonEntity;
import com.geckolib.cache.animation.Animation;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class CannonModel extends GeoModel<CannonEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "cannon");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "textures/entity/cannon.png");
    @Override public Identifier getModelResource(GeoRenderState state) { return MODEL; }
    @Override public Identifier getTextureResource(GeoRenderState state) { return TEXTURE; }
    @Override public Identifier getAnimationResource(CannonEntity entity) { return MODEL; }
    @Override public Animation getBakedAnimation(CannonEntity entity, String name) { return null; }
}
