package com.example.examplemod.client;

import com.example.examplemod.cannon.CannonEntity;
import com.example.examplemod.network.CannonFirePayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class CannonInputHandler {
    private CannonInputHandler() {}

    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        var player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof CannonEntity cannon && cannon.getDriverPassenger() != player) {
            ClientPacketDistributor.sendToServer(CannonFirePayload.INSTANCE);
            event.setCanceled(true);
        }
    }

}
