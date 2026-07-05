package com.example.examplemod.client;

import com.example.examplemod.cannon.CannonEntity;
import com.example.examplemod.network.CannonFirePayload;
import com.example.examplemod.network.CannonUnloadPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class CannonInputHandler {
    private static boolean jumpWasDown;
    private CannonInputHandler() {}

    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        var player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof CannonEntity cannon && cannon.getLoadedPassenger() == player) {
            ClientPacketDistributor.sendToServer(CannonFirePayload.INSTANCE);
            event.setCanceled(true);
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        boolean jumpDown = minecraft.options.keyJump.isDown();
        if (player != null && player.getVehicle() instanceof CannonEntity cannon
                && cannon.getLoadedPassenger() == player && jumpDown && !jumpWasDown) {
            ClientPacketDistributor.sendToServer(CannonUnloadPayload.INSTANCE);
        }
        jumpWasDown = jumpDown;
    }
}
