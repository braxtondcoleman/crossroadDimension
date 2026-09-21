package com.example.examplemod.encounter;

import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import com.example.examplemod.tanuki.TanukiEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

public final class EncounterEvents {
    @SubscribeEvent
    public void recruitTanuki(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof TanukiEntity tanuki) || !event.getEntity().isShiftKeyDown()
                || event.getHand() != InteractionHand.MAIN_HAND || event.getEntity().isSpectator()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer player) TanukiRecruitment.recruit(player, tanuki);
    }

    @SubscribeEvent
    public void started(ServerStartedEvent event) {
        var server = event.getServer();
        for (var e : EncounterSavedData.get(server).all()) EncounterManager.cleanup(server, e.id());
    }
    @SubscribeEvent
    public void chunkLoaded(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var server = level.getServer();
        var pos = event.getChunk().getPos();
        if (server.isSameThread() && EncounterSavedData.get(server)
                .inChunk(level.dimension().identifier().toString(), pos.x(), pos.z()).isEmpty()) return;
        // Always enqueue relevant work, including on the server thread: Load may fire before FULL is accessible.
        server.schedule(new TickTask(server.getTickCount(), () -> {
            var data = EncounterSavedData.get(server);
            for (var id : data.inChunk(level.dimension().identifier().toString(), pos.x(), pos.z()))
                EncounterManager.cleanup(server, id);
        }));
    }
    @SubscribeEvent
    public void entityRemoved(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var reason = event.getEntity().getRemovalReason();
        if (reason == null || !reason.shouldDestroy()) return; // Unloading and dimension travel retain ownership.
        var data = EncounterSavedData.get(level.getServer());
        var id = data.entityOwner(event.getEntity().getUUID());
        if (id != null) EncounterManager.transferEntity(level.getServer(), id, event.getEntity().getUUID());
    }
    @SubscribeEvent
    public void entityJoined(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var data = EncounterSavedData.get(level.getServer());
        var id = data.entityOwner(event.getEntity().getUUID());
        if (!(event.getEntity() instanceof net.minecraft.world.entity.player.Player)
                && id != null && data.find(id).state() == EncounterInstance.State.CLEANUP) {
            event.setCanceled(true);
            event.getEntity().discard();
            EncounterManager.transferEntity(level.getServer(), id, event.getEntity().getUUID());
        }
    }
}
