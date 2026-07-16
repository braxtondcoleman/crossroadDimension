package com.example.examplemod.client.render;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.tanuki.TanukiEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class TanukiModel extends GeoModel<TanukiEntity> {
    public static final DataTicket<TanukiEntity.TanukiForm> TANUKI_FORM =
            DataTicket.create("tanuki_form", TanukiEntity.TanukiForm.class);
    public static final DataTicket<Boolean> TANUKI_SHOW_ANIMAL_LEAF =
            DataTicket.create("tanuki_show_animal_leaf", Boolean.class);
    public static final DataTicket<Boolean> TANUKI_HIDE_SLEEPING_LEGS =
            DataTicket.create("tanuki_hide_sleeping_legs", Boolean.class);
    private static final Identifier ANIMAL_MODEL = Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "tanuki/tanuki");
    private static final Identifier VILLAGER_MODEL = Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "tanuki/tanuki_villager");
    private static final Identifier ANIMAL_TEXTURE = Identifier.fromNamespaceAndPath(
            CrossroadDimension.MODID,
            "textures/entity/tanuki/tanuki.png");
    private static final Identifier VILLAGER_TEXTURE = Identifier.fromNamespaceAndPath(
            CrossroadDimension.MODID,
            "textures/entity/tanuki/tanuki_villager.png");

    @Override
    public Identifier getModelResource(GeoRenderState state) {
        return state.getOrDefaultGeckolibData(TANUKI_FORM, TanukiEntity.TanukiForm.ANIMAL) == TanukiEntity.TanukiForm.VILLAGER
                ? VILLAGER_MODEL
                : ANIMAL_MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState state) {
        return state.getOrDefaultGeckolibData(TANUKI_FORM, TanukiEntity.TanukiForm.ANIMAL) == TanukiEntity.TanukiForm.VILLAGER
                ? VILLAGER_TEXTURE
                : ANIMAL_TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(TanukiEntity entity) {
        return entity.isVillagerForm() ? VILLAGER_MODEL : ANIMAL_MODEL;
    }
}
