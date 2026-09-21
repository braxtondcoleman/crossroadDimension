package com.example.examplemod.client;

import com.example.examplemod.network.HudNotificationPayload;
import com.example.examplemod.network.OpenCrystalMenuPayload;
import com.example.examplemod.network.OpenGuildDeskPayload;
import net.minecraft.client.Minecraft;

public final class ClientNetworkHandlers {
    private ClientNetworkHandlers() {
    }

    public static void openCrystalMenu(OpenCrystalMenuPayload payload) {
        Minecraft.getInstance().setScreen(new CrossroadsCrystalScreen(payload));
    }

    public static void hudNotification(HudNotificationPayload payload) {
        HudNotificationOverlay.push(payload.message());
    }

    public static void openHearth(com.example.examplemod.network.OpenHearthPayload payload) {
        Minecraft.getInstance().setScreen(new HearthScreen(payload));
    }

    public static void settlementFoundationState(com.example.examplemod.network.SettlementFoundationStatePayload payload) {
        if (Minecraft.getInstance().screen instanceof HearthScreen hearth) hearth.updateFoundation(payload.unlocked());
    }

    public static void residentHomeState(com.example.examplemod.network.ResidentHomeStatePayload payload) {
        if (Minecraft.getInstance().screen instanceof HearthScreen hearth) hearth.updateHome(payload);
    }

    public static void openGuildDesk(OpenGuildDeskPayload payload) {
        Minecraft.getInstance().setScreen(new ContractDeskScreen(payload));
    }
}
