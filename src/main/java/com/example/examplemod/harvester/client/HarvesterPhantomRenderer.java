package com.example.examplemod.harvester.client;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.harvester.HarvesterPhantomEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.PhantomRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public final class HarvesterPhantomRenderer extends MobRenderer<HarvesterPhantomEntity, PhantomRenderState, HarvesterPhantomModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            CrossroadDimension.MODID,
            "textures/entity/harvester_phantom.png");

    public HarvesterPhantomRenderer(EntityRendererProvider.Context context) {
        super(context, new HarvesterPhantomModel(context.bakeLayer(HarvesterPhantomModel.LAYER_LOCATION)), 0.75F);
        addLayer(new HarvesterPhantomEyesLayer(this));
    }

    @Override
    public Identifier getTextureLocation(PhantomRenderState state) {
        return TEXTURE;
    }

    @Override
    public PhantomRenderState createRenderState() {
        return new PhantomRenderState();
    }

    @Override
    public void extractRenderState(HarvesterPhantomEntity entity, PhantomRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.flapTime = entity.getUniqueFlapTickOffset() + state.ageInTicks;
        state.size = entity.getPhantomSize();
    }

    @Override
    protected void scale(PhantomRenderState state, PoseStack poseStack) {
        float scale = 1.0F + 0.15F * state.size;
        poseStack.scale(scale, scale, scale);
        poseStack.translate(0.0F, 1.3125F, 0.1875F);
    }

    @Override
    protected void setupRotations(PhantomRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        super.setupRotations(state, poseStack, bodyRot, entityScale);
        poseStack.mulPose(Axis.XP.rotationDegrees(state.xRot));
    }

    private static final class HarvesterPhantomEyesLayer extends EyesLayer<PhantomRenderState, HarvesterPhantomModel> {
        private static final RenderType EYES = RenderTypes.eyes(Identifier.fromNamespaceAndPath(
                CrossroadDimension.MODID,
                "textures/entity/harvester_phantom_eyes.png"));

        private HarvesterPhantomEyesLayer(RenderLayerParent<PhantomRenderState, HarvesterPhantomModel> renderer) {
            super(renderer);
        }

        @Override
        public RenderType renderType() {
            return EYES;
        }
    }
}
