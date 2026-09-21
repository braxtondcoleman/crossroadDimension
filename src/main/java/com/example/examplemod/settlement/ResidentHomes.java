package com.example.examplemod.settlement;

import com.example.examplemod.CrossroadDimension;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.*;

/** Small home/arrival ledger, independent of capacity and Guild progression. */
public final class ResidentHomes extends SavedData {
    public enum Status { NEEDS_HOME, MOVING_IN, MOVED_IN }
    public record Room(String dimension, BlockPos bed, List<BlockPos> footprint, int usableArea, boolean valid) {
        static final Codec<Room> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("dimension").forGetter(Room::dimension), BlockPos.CODEC.fieldOf("bed").forGetter(Room::bed),
                BlockPos.CODEC.listOf().fieldOf("footprint").forGetter(Room::footprint), Codec.INT.fieldOf("usable_area").forGetter(Room::usableArea),
                Codec.BOOL.fieldOf("valid").forGetter(Room::valid)).apply(i, Room::new));
        public Room { bed = bed.immutable(); footprint = List.copyOf(footprint); }
    }
    public record Home(UUID owner, String resident, UUID entityId, CompoundTag entity, Status status, Optional<Room> room, String message, PartnerProgress partner) {
        static final Codec<UUID> UUID_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);
        static final Codec<Home> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUID_CODEC.fieldOf("owner").forGetter(Home::owner), Codec.STRING.fieldOf("resident").forGetter(Home::resident),
                UUID_CODEC.fieldOf("entity_id").forGetter(Home::entityId), CompoundTag.CODEC.fieldOf("entity").forGetter(Home::entity),
                Codec.STRING.xmap(Status::valueOf, Status::name).fieldOf("status").forGetter(Home::status),
                Room.CODEC.optionalFieldOf("room").forGetter(Home::room), Codec.STRING.optionalFieldOf("message", "").forGetter(Home::message),
                PartnerProgress.CODEC.optionalFieldOf("partner", PartnerProgress.INITIAL).forGetter(Home::partner)
        ).apply(i, Home::new));
        public Home(UUID owner,String resident,UUID entityId,CompoundTag entity,Status status,Optional<Room> room,String message) {
            this(owner,resident,entityId,entity,status,room,message,PartnerProgress.INITIAL);
        }
        public Home change(Status state, Optional<Room> claim, String reason) { return new Home(owner,resident,entityId,entity,state,claim,reason,partner); }
        public Home withPartner(PartnerProgress value) { return new Home(owner,resident,entityId,entity,status,room,message,value); }
    }
    private record Key(UUID owner, String resident) {}
    private record ChunkKey(String dimension, int x, int z) {}
    private static final Map<MinecraftServer, ResidentHomes> LOADED = new WeakHashMap<>();
    public static ResidentHomes loaded(MinecraftServer server) { return LOADED.get(server); }
    private final Map<Key, Home> homes = new HashMap<>();
    private final Map<ChunkKey, Set<Key>> chunks = new HashMap<>();
    private final Map<UUID, Home> entities = new HashMap<>();
    public static final Codec<ResidentHomes> CODEC = RecordCodecBuilder.create(i -> i.group(
            Home.CODEC.listOf().optionalFieldOf("homes", List.of()).forGetter(ResidentHomes::all)).apply(i, ResidentHomes::new));
    private static final SavedDataType<ResidentHomes> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID,"resident_homes"), () -> new ResidentHomes(List.of()), CODEC);
    private ResidentHomes(List<Home> entries) { entries.forEach(h -> homes.put(new Key(h.owner(),h.resident()),h)); index(); }
    public static ResidentHomes get(MinecraftServer server) {
        if (!server.isSameThread()) throw new IllegalStateException("Home changes require the server thread");
        var data = server.getDataStorage().computeIfAbsent(TYPE);
        LOADED.put(server,data); return data;
    }
    public Home find(UUID owner, String id) { return homes.get(new Key(owner,id)); }
    public Home entity(UUID id) { return entities.get(id); }
    public List<Home> all() { return List.copyOf(homes.values()); }
    public void put(Home home) { homes.put(new Key(home.owner(),home.resident()),home); index(); setDirty(); }
    public void remove(UUID owner,String id) { if (homes.remove(new Key(owner,id)) != null) { index(); setDirty(); } }
    public List<Home> inChunk(String dimension,int x,int z) {
        return chunks.getOrDefault(new ChunkKey(dimension,x,z),Set.of()).stream().map(homes::get).toList();
    }
    private void index() {
        chunks.clear(); entities.clear();
        for (Home home : homes.values()) {
            entities.put(home.entityId(),home);
            home.room().ifPresent(room -> room.footprint().forEach(pos -> chunks.computeIfAbsent(
                    new ChunkKey(room.dimension(),pos.getX()>>4,pos.getZ()>>4), k -> new HashSet<>()).add(new Key(home.owner(),home.resident()))));
        }
    }
    public SettlementResident view(UUID owner, SettlementResident resident) {
        Home h = find(owner,resident.id());
        if (h == null) return resident; // Existing live residents/admin records are never recreated implicitly.
        String info = h.room().map(r -> "Bed: " + r.bed().toShortString() + "\nRealm: " + r.dimension() + "\nUsable area: " + r.usableArea()
                + "\nHome: " + (r.valid() ? "Valid at assignment" : "Needs attention")).orElse("Choose Assign Home, then use the Residency Token on a bed in your Crossroad.");
        if (!h.message().isBlank()) info += "\n" + h.message();
        return new SettlementResident(resident.id(),resident.name(),resident.service(),h.status().name(),info + "\n\n" + PartnerService.describe(h),PartnerService.action(h));
    }
}
