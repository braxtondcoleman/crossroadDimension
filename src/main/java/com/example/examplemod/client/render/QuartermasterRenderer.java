package com.example.examplemod.client.render;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.guild.QuartermasterEntity;
import com.geckolib.constant.DefaultAnimations;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

/** Standard GeckoLib 5 entity renderer; DefaultedEntityGeoModel also supplies head tracking. */
public final class QuartermasterRenderer extends GeoEntityRenderer<QuartermasterEntity, EntityRenderState> {
    private static final Identifier ASSET = Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "quarter_master");

    public QuartermasterRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<QuartermasterEntity>(ASSET));
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void adjustModelBonesForRender(RenderPassInfo renderPassInfo, BoneSnapshots snapshots) {
        DefaultAnimations.hardcodedHeadRotation(renderPassInfo, snapshots, "head");
    }
}
