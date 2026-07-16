package com.example.examplemod.client.render;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.harvester.client.HarvesterPhantomModel;
import com.example.examplemod.harvester.client.HarvesterPhantomRenderer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class ClientRenderRegistration {
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HarvesterPhantomModel.LAYER_LOCATION, HarvesterPhantomModel::createBodyLayer);
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CrossroadDimension.CROSSROADS_CRYSTAL_BLOCK_ENTITY.get(), CrossroadCrystalRenderer::new);
        event.registerEntityRenderer(CrossroadDimension.QUARTERMASTER.get(), QuartermasterRenderer::new);
        event.registerEntityRenderer(CrossroadDimension.CANNON.get(), CannonRenderer::new);
        event.registerEntityRenderer(CrossroadDimension.HARVESTER_PHANTOM.get(), HarvesterPhantomRenderer::new);
        event.registerEntityRenderer(CrossroadDimension.TANUKI.get(), TanukiRenderer::new);
    }
}
