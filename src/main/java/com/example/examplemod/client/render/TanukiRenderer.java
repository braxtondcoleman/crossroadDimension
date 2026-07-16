package com.example.examplemod.client.render;

import com.example.examplemod.tanuki.TanukiEntity;
import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public final class TanukiRenderer extends GeoEntityRenderer<TanukiEntity, LivingEntityRenderState> {
    private static final String[] SLEEPING_LEG_BONES = {"front_left", "front_right", "back_left", "back_right"};

    public TanukiRenderer(EntityRendererProvider.Context context) {
        super(context, new TanukiModel());
        shadowRadius = 0.35F;
    }

    @Override
    public void addRenderData(TanukiEntity entity, @Nullable Void relatedObject, LivingEntityRenderState state, float partialTick) {
        GeoRenderState geckoState = (GeoRenderState)(Object)state;
        geckoState.addGeckolibData(TanukiModel.TANUKI_FORM, entity.getForm());
        geckoState.addGeckolibData(TanukiModel.TANUKI_SHOW_ANIMAL_LEAF, entity.shouldShowAnimalLeaf());
        geckoState.addGeckolibData(TanukiModel.TANUKI_HIDE_SLEEPING_LEGS, entity.shouldHideSleepingLegs());
    }

    @Override
    @SuppressWarnings("rawtypes")
    public void adjustModelBonesForRender(RenderPassInfo info, BoneSnapshots snapshots) {
        TanukiEntity.TanukiForm form = (TanukiEntity.TanukiForm)info.getOrDefaultGeckolibData(
                TanukiModel.TANUKI_FORM,
                TanukiEntity.TanukiForm.ANIMAL);
        boolean showAnimalLeaf = Boolean.TRUE.equals(info.getOrDefaultGeckolibData(TanukiModel.TANUKI_SHOW_ANIMAL_LEAF, false));
        boolean hideSleepingLegs = Boolean.TRUE.equals(info.getOrDefaultGeckolibData(TanukiModel.TANUKI_HIDE_SLEEPING_LEGS, false));
        snapshots.ifPresent("leaf", bone -> {
            boolean hideLeaf = form != TanukiEntity.TanukiForm.ANIMAL || !showAnimalLeaf;
            bone.skipRender(hideLeaf).skipChildrenRender(hideLeaf);
        });
        if (hideSleepingLegs) {
            for (String legBone : SLEEPING_LEG_BONES) {
                snapshots.ifPresent(legBone, bone -> bone.skipRender(true).skipChildrenRender(true));
            }
        }
        snapshots.ifPresent("head", bone -> {
            float pitch = geckoFloat(info.getOrDefaultGeckolibData(DataTickets.ENTITY_PITCH, 0.0F));
            float yaw = geckoFloat(info.getOrDefaultGeckolibData(DataTickets.ENTITY_YAW, 0.0F));
            if (form == TanukiEntity.TanukiForm.ANIMAL) {
                yaw = Mth.clamp(yaw, -45.0F, 45.0F);
                pitch = Mth.clamp(pitch, -55.0F, 25.0F);
            } else {
                yaw = Mth.clamp(yaw, -85.0F, 85.0F);
                pitch = Mth.clamp(pitch, -45.0F, 45.0F);
            }
            bone.setRotX(-pitch * Mth.DEG_TO_RAD);
            bone.setRotY(-yaw * Mth.DEG_TO_RAD);
        });
    }

    private static float geckoFloat(Object value) {
        return value instanceof Number number ? number.floatValue() : 0.0F;
    }
}
