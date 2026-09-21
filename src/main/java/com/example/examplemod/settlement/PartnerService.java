package com.example.examplemod.settlement;

import com.example.examplemod.tanuki.TanukiEntity;
import com.example.examplemod.hearth.HearthSavedData;
import com.example.examplemod.util.MagicalPoof;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.*;

/** One partner capability, evaluated on explicit actions and local room changes, never on ticks. */
public final class PartnerService {
    public static final int REQUIRED_TIER=2, REQUIRED_SPACE=20, WORK_TICKS=60;
    public static final int BAMBOO_COST=16, STICK_OUTPUT=4, STRING_COST=3, SCAFFOLD_OUTPUT=6;
    private static final Map<MinecraftServer,Set<UUID>> QUEUED=new WeakHashMap<>();
    private PartnerService() {}
    private static ServerLevel level(MinecraftServer server,ResidentHomes.Home h) {
        return h.room().map(r -> server.getLevel(ResourceKey.create(Registries.DIMENSION,Identifier.parse(r.dimension())))).orElse(null);
    }
    public static ResidentHomes.Home refresh(MinecraftServer server,ResidentHomes.Home h) {
        if(h==null)return null;
        h=ResidentHomes.get(server).find(h.owner(),h.resident());
        if(h==null)return null;
        var p=h.room().isPresent() ? RoomFacilities.scan(level(server,h),h) : h.partner();
        if(!p.equals(h.partner())) { h=h.withPartner(p);ResidentHomes.get(server).put(h); }
        return h;
    }
    public static List<String> missing(ResidentHomes.Home h) {
        var p=h.partner();var reasons=new ArrayList<String>();
        if(h.status()!=ResidentHomes.Status.MOVED_IN)reasons.add("Resident must be moved in");
        if(p.tier()<REQUIRED_TIER)reasons.add("Partner Tier " + REQUIRED_TIER + " required");
        if(h.room().isEmpty() || !h.room().get().valid())reasons.add("A valid assigned home is required");
        if(!p.checked())reasons.add("Visit/load the claimed room and refresh facilities");
        else {
            if(!p.bed())reasons.add("Assigned bed is missing");
            if(p.space()<REQUIRED_SPACE)reasons.add("Need " + REQUIRED_SPACE + " usable floor spaces (currently " + p.space() + ")");
            if(!p.storage())reasons.add("Storage missing: chest or barrel inside claimed room");
            if(!p.crafting())reasons.add("Crafting table missing inside claimed room");
        }
        return reasons;
    }
    public static String action(ResidentHomes.Home h) {
        if(h.partner().working())return "WORKING";
        if(h.partner().trader()==2)return missing(h).isEmpty()?"ACTIVE":"INACTIVE";
        return missing(h).isEmpty()?"AVAILABLE":"LOCKED";
    }
    public static String describe(ResidentHomes.Home h) {
        var p=h.partner();String status=action(h);
        String text="Partner Tier " + p.tier() + "\nUsable room space: " + p.space() + (p.checked()?"":" (last checked)")
                + "\nFacilities: bed " + yes(p.bed()) + ", storage " + yes(p.storage()) + ", crafting " + yes(p.crafting())
                + "\nTanuki Trader " + (p.trader()==2?"II":"I") + " - "
                + (p.trader()==2 ? (status.equals("ACTIVE")?"active":"inactive (progress retained)")
                    : h.status()==ResidentHomes.Status.MOVED_IN && p.checked() && p.bed()?"active":"inactive: moved-in home and bed required")
                + (p.trader()==1 ? "\nTrader II upgrade: " + status : "")
                + "\nTrade: hold " + BAMBOO_COST + " bamboo and interact for " + STICK_OUTPUT + " sticks.";
        if(p.trader()==2)text += "\nTrader II: hold " + STRING_COST + " string and interact for " + SCAFFOLD_OUTPUT + " scaffolding.";
        text += "\nTrader II requirements: moved in, Tier " + REQUIRED_TIER + ", " + REQUIRED_SPACE + " usable spaces, bed, storage, crafting table.";
        var missing=missing(h);
        if(!missing.isEmpty())text += "\nUnmet: " + String.join("; ",missing) + ".";
        if(status.equals("AVAILABLE"))text += "\nUpgrade AVAILABLE. Start [U / Enter].";
        if(p.working())text += "\nWorking... completes after a short loaded-room delay.";
        text += "\nRefresh claimed room facilities [R].";
        return text;
    }
    private static String yes(boolean value){return value?"yes":"no";}
    private static ResidentHomes.Home owned(ServerPlayer player,String id) {
        if(!HearthSavedData.get(player).foundationUnlocked(player.getUUID()) || SettlementSavedData.snapshot(player).residents().stream().noneMatch(r->r.id().equals(id)))return null;
        return ResidentHomes.get(player.level().getServer()).find(player.getUUID(),id);
    }
    public static void request(ServerPlayer player,String id,boolean start) {
        var server=player.level().getServer();var h=refresh(server,owned(player,id));
        if(h==null){say(player,"No partner home record exists for that resident.");return;}
        if(start) {
            if(!action(h).equals("AVAILABLE")){say(player,"Trader II: " + (h.partner().trader()==2?"already earned":String.join("; ",missing(h))));}
            else {h=h.withPartner(h.partner().project(true,1));ResidentHomes.get(server).put(h);resume(server,h);say(player,"Tanuki is working on Trader II...");}
        }
        ResidentHomeService.notifyHome(server,h);
    }
    public static boolean setTier(ServerPlayer player,String id,int tier) {
        if(tier<1 || tier>100)return false;
        var server=player.level().getServer();var h=owned(player,id);if(h==null)return false;
        h=h.withPartner(h.partner().tier(tier));ResidentHomes.get(server).put(h);
        h=refresh(server,h);ResidentHomeService.notifyHome(server,h);return true;
    }
    private static String timer(ResidentHomes.Home h){return "crossroaddimension:partner_upgrade/"+h.entityId();}
    public static void resume(MinecraftServer server,ResidentHomes.Home home) {
        var h=refresh(server,home);
        if(h==null || !h.partner().working())return;
        var level=level(server,h);
        // UUID lookup is only against loaded entities. Never create or load a resident for an upgrade.
        if(level==null || !h.partner().checked() || !(level.getEntity(h.entityId()) instanceof TanukiEntity))return;
        server.getScheduledEvents().schedule(timer(h),server.overworld().getGameTime()+WORK_TICKS,new PartnerUpgradeCallback(h.owner(),h.resident()));
    }
    public static void complete(MinecraftServer server,UUID owner,String resident) {
        var data=ResidentHomes.get(server);var h=refresh(server,data.find(owner,resident));
        if(h==null || !h.partner().working())return;
        var level=level(server,h);
        if(level==null || !h.partner().checked() || !(level.getEntity(h.entityId()) instanceof TanukiEntity tanuki))return; // Resume on load.
        boolean ready=missing(h).isEmpty();h=h.withPartner(h.partner().project(false,ready?2:1));data.put(h);
        ResidentHomeService.notifyHome(server,h);
        if(ready)MagicalPoof.play(level,tanuki.position());
    }
    public static void changed(ServerLevel level,BlockPos pos) {
        var server=level.getServer();if(!server.isSameThread())return;
        var data=ResidentHomes.loaded(server);if(data==null)return;
        for(var h:data.inChunk(level.dimension().identifier().toString(),pos.getX()>>4,pos.getZ()>>4)) {
            var room=h.room().orElseThrow();
            if(room.footprint().stream().noneMatch(p->p.getX()==pos.getX() && p.getZ()==pos.getZ() && pos.getY()>=p.getY()-1 && pos.getY()<=p.getY()+1))continue;
            var queued=QUEUED.computeIfAbsent(server,s->new HashSet<>());
            if(!queued.add(h.entityId()))continue;
            server.schedule(new TickTask(server.getTickCount(),()->{
                queued.remove(h.entityId());var current=refresh(server,data.find(h.owner(),h.resident()));
                if(current!=null)ResidentHomeService.notifyHome(server,current);
            }));
        }
    }
    /** Owner-only direct prototype exchanges; no merchant economy or recruitment changes. */
    public static boolean trade(ServerPlayer player,TanukiEntity tanuki) {
        var server=player.level().getServer();var h=ResidentHomes.get(server).entity(tanuki.getUUID());
        if(h==null || !h.owner().equals(player.getUUID()))return false;
        var held=player.getMainHandItem();
        if(!held.isEmpty() && !held.is(Items.BAMBOO) && !held.is(Items.STRING))return false;
        h=refresh(server,owned(player,h.resident()));if(h==null)return false;
        ResidentHomeService.notifyHome(server,h);
        if(h.status()!=ResidentHomes.Status.MOVED_IN || !h.partner().checked() || !h.partner().bed()) {say(player,"Trader unavailable: a loaded, moved-in home with its assigned bed is required.");return true;}
        if(held.isEmpty()) {say(player,"Trader I: " + BAMBOO_COST + " bamboo -> " + STICK_OUTPUT + " sticks. Trader II: " + (h.partner().trader()==2 && missing(h).isEmpty()?STRING_COST + " string -> " + SCAFFOLD_OUTPUT + " scaffolding":"unavailable; check Hearth requirements") + ". Hold the payment and interact.");return true;}
        boolean expanded=held.is(Items.STRING);
        if(expanded && (h.partner().trader()!=2 || !missing(h).isEmpty())) {say(player,"Trader II unavailable: " + (h.partner().trader()!=2?"complete the Hearth upgrade":String.join("; ",missing(h))));return true;}
        int cost=expanded?STRING_COST:BAMBOO_COST;
        if(held.getCount()<cost){say(player,"Hold at least " + cost + " " + (expanded?"string":"bamboo") + ".");return true;}
        held.shrink(cost);var output=new ItemStack(expanded?Items.SCAFFOLDING:Items.STICK,expanded?SCAFFOLD_OUTPUT:STICK_OUTPUT);
        if(!player.getInventory().add(output))player.drop(output,false);
        say(player,"Tanuki trade complete.");return true;
    }
    private static void say(ServerPlayer player,String text){player.sendSystemMessage(Component.literal(text));}
}
