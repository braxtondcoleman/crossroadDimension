package com.example.examplemod.settlement;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
public final class ResidentHomeEvents {
    @SubscribeEvent public void trade(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if(event.getEntity().isShiftKeyDown() || event.getEntity().isSpectator() || event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND
                || !(event.getTarget() instanceof com.example.examplemod.tanuki.TanukiEntity tanuki))return;
        if(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player && PartnerService.trade(player,tanuki)) {
            event.setCanceled(true);event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        }
    }
    @SubscribeEvent public void tokenUse(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (!event.getItemStack().is(com.example.examplemod.CrossroadDimension.RESIDENCY_TOKEN.get()) || event.getEntity().isSpectator()) return;
        // Bed interaction normally precedes Item.useOn. Consume this click before sleep/explosion behavior.
        event.setCanceled(true); event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)
            ResidentHomeService.assign(player,event.getItemStack(),event.getPos());
    }
    @SubscribeEvent public void started(ServerStartedEvent event){
        for(var home:ResidentHomes.get(event.getServer()).all()){ResidentHomeService.schedule(event.getServer(),home);PartnerService.resume(event.getServer(),home);}
    }
    @SubscribeEvent public void loaded(ChunkEvent.Load event){
        if(!(event.getLevel() instanceof ServerLevel level))return;
        var pos=event.getChunk().getPos();var server=level.getServer();
        server.schedule(new TickTask(server.getTickCount(),()->{
            for(var h:ResidentHomes.get(server).inChunk(level.dimension().identifier().toString(),pos.x(),pos.z())){ResidentHomeService.schedule(server,h);PartnerService.resume(server,h);ResidentHomeService.notifyHome(server,h);}
        }));
    }
    @SubscribeEvent public void unloaded(ChunkEvent.Unload event){
        if(!(event.getLevel() instanceof ServerLevel level))return;
        var pos=event.getChunk().getPos();var server=level.getServer();
        server.schedule(new TickTask(server.getTickCount(),()->{
            for(var h:ResidentHomes.get(server).inChunk(level.dimension().identifier().toString(),pos.x(),pos.z())) {
                if(h.status()==ResidentHomes.Status.MOVING_IN)server.getScheduledEvents().remove(ResidentHomeService.timerId(h));
                ResidentHomeService.notifyHome(server,h);
            }
        }));
    }
    @SubscribeEvent public void joined(EntityJoinLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel level) || ResidentHomeService.arriving(event.getEntity().getUUID()))return;
        var home=ResidentHomes.get(level.getServer()).entity(event.getEntity().getUUID());
        if(home!=null && home.status()==ResidentHomes.Status.MOVED_IN) {
            var server=level.getServer();server.schedule(new TickTask(server.getTickCount(),()-> {
                var current=ResidentHomes.get(server).find(home.owner(),home.resident());
                PartnerService.resume(server,current);
            }));
        }
        // An old source-chunk copy of a serialized, waiting resident must never become a second active NPC.
        if(home!=null && home.status()!=ResidentHomes.Status.MOVED_IN){event.setCanceled(true);event.getEntity().discard();}
    }
}
