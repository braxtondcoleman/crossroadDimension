package com.example.examplemod.harvester;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ModifyCustomSpawnersEvent;

/** Server lifecycle hooks required by the harvester's passenger contract. */
public final class HarvesterPhantomEvents {
    @SubscribeEvent
    public void addCustomSpawner(ModifyCustomSpawnersEvent event) {
        event.addCustomSpawner(new HarvesterPhantomSpawner());
    }

    @SubscribeEvent
    public void preventVoluntaryDismount(EntityMountEvent event) {
        if (!event.getLevel().isClientSide() && event.isDismounting()
                && event.getEntityBeingMounted() instanceof HarvesterPhantomEntity phantom
                && !phantom.canPassengerDismount(event.getEntityMounting())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void releaseBeforeDimensionTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof Player player && player.getVehicle() instanceof HarvesterPhantomEntity phantom) {
            phantom.handlePlayerUnavailable(player);
        }
    }

    @SubscribeEvent
    public void releaseOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player.getVehicle() instanceof HarvesterPhantomEntity phantom) phantom.handlePlayerUnavailable(player);
    }
}
