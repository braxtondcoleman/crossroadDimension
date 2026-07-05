package com.example.examplemod.client.render;

import com.example.examplemod.cannon.CannonEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.jspecify.annotations.Nullable;

public final class CannonRenderer extends GeoEntityRenderer<CannonEntity, CannonRenderState> {
    public CannonRenderer(EntityRendererProvider.Context context) { super(context, new CannonModel()); }
    @Override public CannonRenderState createRenderState(CannonEntity entity, @Nullable Void relatedObject) { return new CannonRenderState(); }
    @Override public void extractRenderState(CannonEntity entity, CannonRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.barrelPitch = entity.getBarrelPitch();
        state.leftWheelRotation = entity.getLeftWheelRotation();
        state.rightWheelRotation = entity.getRightWheelRotation();
    }
    @Override @SuppressWarnings("rawtypes") public void adjustModelBonesForRender(RenderPassInfo info, BoneSnapshots snapshots) {
        CannonRenderState state = (CannonRenderState)(Object)info.renderState();
        snapshots.ifPresent("CannonHead", bone -> bone.setRotX(state.barrelPitch * ((float)Math.PI / 180.0F)));
        snapshots.ifPresent("CannonLeftWheel", bone -> bone.setRotX(state.leftWheelRotation));
        snapshots.ifPresent("CannonRightWheel", bone -> bone.setRotX(-state.rightWheelRotation));
    }
}
