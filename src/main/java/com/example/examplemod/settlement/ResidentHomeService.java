package com.example.examplemod.settlement;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.hearth.HearthSavedData;
import com.example.examplemod.realm.PocketRealmManager;
import com.example.examplemod.tanuki.TanukiEntity;
import com.example.examplemod.util.MagicalPoof;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.*;

public final class ResidentHomeService {
    private static final Set<UUID> ARRIVING = new HashSet<>();
    private ResidentHomeService() {}
    public static boolean arriving(UUID id) { return ARRIVING.contains(id); }
    public static ResidentHomes.Home capture(ServerPlayer player, TanukiEntity tanuki, String resident) {
        if (tanuki.isPassenger() || tanuki.isVehicle()) throw new IllegalStateException("Remove riders/passengers before recruiting.");
        var output=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,player.registryAccess());
        if (!tanuki.save(output)) throw new IllegalStateException("Could not preserve this Tanuki's state.");
        var tag=output.buildResult();
        tag.remove("Passengers");
        return new ResidentHomes.Home(player.getUUID(),resident,tanuki.getUUID(),tag,ResidentHomes.Status.NEEDS_HOME,Optional.empty(),"");
    }
    public static void issueToken(ServerPlayer player,String resident) {
        var h=ResidentHomes.get(player.level().getServer()).find(player.getUUID(),resident);
        if (!HearthSavedData.get(player).foundationUnlocked(player.getUUID()) || h==null || h.status()!=ResidentHomes.Status.NEEDS_HOME
                || SettlementSavedData.snapshot(player).residents().stream().noneMatch(r->r.id().equals(resident))) {
            tell(player,"Select a resident who Needs a Home."); return;
        }
        for(int i=0;i<player.getInventory().getContainerSize();i++) {
            var stack=player.getInventory().getItem(i);
            if (stack.is(CrossroadDimension.RESIDENCY_TOKEN.get()) && tokenData(stack).getString("resident").orElse("").equals(resident)
                    && tokenData(stack).getString("owner").orElse("").equals(player.getUUID().toString())) {
                tell(player,"Your resident-bound token is already in your inventory. Use it on a bed in your Crossroad.");return;
            }
        }
        var token=new ItemStack(CrossroadDimension.RESIDENCY_TOKEN.get());
        var tag=new CompoundTag(); tag.putString("owner",player.getUUID().toString()); tag.putString("resident",resident);
        token.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        token.set(DataComponents.CUSTOM_NAME,Component.literal("Residency Token: " + resident));
        if (!player.getInventory().add(token)) { tell(player,"Make one inventory slot free, then choose Assign Home again.");return; }
        tell(player,"Residency Token received. Use it on a bed in an enclosed room in your Crossroad.");
    }
    private static CompoundTag tokenData(ItemStack stack) { return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag(); }
    public static void assign(ServerPlayer player,ItemStack token,BlockPos clicked) {
        var tag=tokenData(token);
        if (!tag.getString("owner").orElse("").equals(player.getUUID().toString())) { tell(player,"This Residency Token belongs to another player.");return; }
        String resident=tag.getString("resident").orElse("");
        var server=player.level().getServer(); var data=ResidentHomes.get(server); var h=data.find(player.getUUID(),resident);
        if (h==null || h.status()!=ResidentHomes.Status.NEEDS_HOME || !HearthSavedData.get(player).foundationUnlocked(player.getUUID())
                || SettlementSavedData.snapshot(player).residents().stream().noneMatch(r->r.id().equals(resident))) {
            tell(player,"This assignment is no longer available. Select a resident who Needs a Home.");return;
        }
        try {
            var realm=new PocketRealmManager().findRealm(player).orElseThrow(()->new IllegalStateException("Establish your Crossroad first."));
            if (!realm.levelKey().equals(player.level().dimension())) throw new IllegalStateException("Assign homes only inside your own Crossroad.");
            var room=RoomValidator.validate(player.level(),clicked);
            var cells=new HashSet<>(room.footprint());
            for(var other:data.all()) if (!other.entityId().equals(h.entityId()) && other.room().isPresent()) {
                var claimed=other.room().get();
                if (claimed.valid() && claimed.dimension().equals(room.dimension()) && claimed.footprint().stream().anyMatch(cells::contains))
                    throw new IllegalStateException("This room overlaps another resident's private room.");
            }
            var updated=h.change(ResidentHomes.Status.MOVING_IN,Optional.of(room),"Moving in after a short delay while this room is loaded.");
            data.put(updated); token.shrink(1); schedule(server,updated); notifyHome(server,updated);
            tell(player,"Home assigned. Your resident is Moving In.");
        } catch(IllegalStateException error) {
            var updated=h.change(ResidentHomes.Status.NEEDS_HOME,h.room(),error.getMessage()); data.put(updated); notifyHome(server,updated);
            tell(player,"Home not assigned: " + error.getMessage());
        }
    }
    public static String timerId(ResidentHomes.Home h) { return "crossroaddimension:move_in/"+h.entityId(); }
    public static void schedule(MinecraftServer server,ResidentHomes.Home h) {
        if (h.status()!=ResidentHomes.Status.MOVING_IN || h.room().isEmpty()) return;
        server.getScheduledEvents().remove(timerId(h));
        server.getScheduledEvents().schedule(timerId(h),server.overworld().getGameTime()+RoomValidator.MOVE_DELAY_TICKS,new MoveInCallback(h.owner(),h.resident()));
    }
    public static void moveIn(MinecraftServer server,UUID owner,String resident) {
        var data=ResidentHomes.get(server); var h=data.find(owner,resident);
        if(h==null || h.status()!=ResidentHomes.Status.MOVING_IN || h.room().isEmpty()) return;
        var room=h.room().get();
        var level=server.getLevel(ResourceKey.create(Registries.DIMENSION,Identifier.parse(room.dimension())));
        if(level==null || room.footprint().stream().anyMatch(p->!RoomValidator.loaded(level,p))) return;
        if (!RoomValidator.bedIntact(level,room.bed())) { failHome(server,h,"Assigned bed was removed. Choose Assign Home again.");return; }
        // Exact UUID lookups only, never a world/entity scan or a blind second spawn.
        for(var loaded:server.getAllLevels()) if(loaded.getEntity(h.entityId())!=null) {
            failHome(server,h,"The resident already exists in a loaded world; move-in stopped to avoid duplication.");return;
        }
        BlockPos landing=null; double landingOffset=0;
        for(var pos:room.footprint().stream().sorted(Comparator.comparingDouble(p->p.distSqr(room.bed()))).toList()) {
            if(pos.distSqr(room.bed())>16) continue;
            var floor=level.getBlockState(pos.below());
            if(RoomValidator.hazardous(floor) || !floor.isFaceSturdy(level,pos.below(),Direction.UP)
                    || RoomValidator.hazardous(level.getBlockState(pos)) || !level.getBlockState(pos.above()).isAir()) continue;
            double offset=RoomValidator.floorDecorationHeight(level,pos);
            if(offset>0.125)continue;
            var box=new AABB(pos.getX()+0.05,pos.getY()+offset,pos.getZ()+0.05,pos.getX()+0.95,pos.getY()+offset+2,pos.getZ()+0.95);
            if(level.noCollision(null,box) && level.getEntities(null,box).isEmpty()) {landing=pos;landingOffset=offset;break;}
        }
        if(landing==null) {failHome(server,h,"No safe empty arrival space beside the bed. Clear space, then assign again.");return;}
        var entity=EntityType.loadEntityRecursive(h.entity().copy(),level,EntitySpawnReason.LOAD,e->e);
        if(!(entity instanceof TanukiEntity tanuki) || !entity.getUUID().equals(h.entityId())) {failHome(server,h,"Saved Tanuki data could not be restored; no entity spawned.");return;}
        tanuki.setPos(landing.getX()+0.5,landing.getY()+landingOffset,landing.getZ()+0.5);tanuki.setDeltaMovement(Vec3.ZERO);tanuki.fallDistance=0;
        tanuki.getNavigation().stop();tanuki.setPersistenceRequired();
        ARRIVING.add(h.entityId());
        boolean added;
        try { added=level.addFreshEntity(tanuki); } finally { ARRIVING.remove(h.entityId()); }
        if(!added) {failHome(server,h,"Move-in was refused; no duplicate was created. Try assigning again.");return;}
        var updated=h.change(ResidentHomes.Status.MOVED_IN,h.room(),"");data.put(updated);notifyHome(server,updated);
        MagicalPoof.play(level,tanuki.position());
    }
    private static void failHome(MinecraftServer server,ResidentHomes.Home h,String reason) {
        var invalid=h.room().map(r->new ResidentHomes.Room(r.dimension(),r.bed(),r.footprint(),r.usableArea(),false));
        var updated=h.change(ResidentHomes.Status.NEEDS_HOME,invalid,reason);ResidentHomes.get(server).put(updated);notifyHome(server,updated);
        var player=server.getPlayerList().getPlayer(h.owner());if(player!=null)tell(player,reason);
    }
    public static void notifyHome(MinecraftServer server,ResidentHomes.Home h) {
        h=PartnerService.refresh(server,h);if(h==null)return;
        var player=server.getPlayerList().getPlayer(h.owner());if(player==null)return;
        var view=ResidentHomes.get(server).view(h.owner(),new SettlementResident(h.resident(),"Tanuki","Tanuki resident"));
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,new com.example.examplemod.network.ResidentHomeStatePayload(h.resident(),view.homeStatus(),view.homeInfo(),view.partnerAction()));
    }
    private static void tell(ServerPlayer player,String text){player.sendSystemMessage(Component.literal(text));}
}
