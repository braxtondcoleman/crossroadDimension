package com.example.examplemod.settlement;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.hearth.HearthSavedData;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Owner UUID matches PocketRealmData.owner; no level/entity loading, scans, or ticking. */
public final class SettlementSavedData extends SavedData {
    public static final int DEFAULT_RESIDENT_CAPACITY = 4;
    public record Settlement(UUID owner, int capacity, List<SettlementResident> residents) {
        public static final Codec<Settlement> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("owner").forGetter(Settlement::owner),
                Codec.intRange(0, 64).optionalFieldOf("capacity", DEFAULT_RESIDENT_CAPACITY).forGetter(Settlement::capacity),
                SettlementResident.CODEC.listOf().optionalFieldOf("residents", List.of()).forGetter(Settlement::residents)
        ).apply(i, Settlement::new));
        public Settlement { residents = List.copyOf(residents); }
    }
    public enum Registration { ADDED, FOUNDATION_LOCKED, FULL, DUPLICATE }
    public static final Codec<SettlementSavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Settlement.CODEC.listOf().optionalFieldOf("settlements", List.of()).forGetter(SettlementSavedData::values)
    ).apply(i, SettlementSavedData::new));
    public static final SavedDataType<SettlementSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "settlements"),
            () -> new SettlementSavedData(List.of()), CODEC);
    private final Map<UUID, Settlement> settlements = new HashMap<>();
    private SettlementSavedData(List<Settlement> entries) { entries.forEach(s -> settlements.put(s.owner(), s)); }
    private List<Settlement> values() { return List.copyOf(settlements.values()); }
    private static SettlementSavedData data(ServerPlayer owner) {
        return owner.level().getServer().getDataStorage().computeIfAbsent(TYPE);
    }
    private static boolean unlocked(ServerPlayer owner) {
        return HearthSavedData.get(owner).foundationUnlocked(owner.getUUID());
    }
    public static Settlement snapshot(ServerPlayer owner) {
        return unlocked(owner) ? data(owner).getOrCreate(owner.getUUID())
                : new Settlement(owner.getUUID(), DEFAULT_RESIDENT_CAPACITY, List.of());
    }
    /** Explicit server-thread entry point for future recruitment; only the owner's settlement is touched. */
    public static Registration register(ServerPlayer owner, SettlementResident resident) {
        if (!unlocked(owner)) return Registration.FOUNDATION_LOCKED;
        return data(owner).addRecord(owner.getUUID(), resident);
    }
    public static boolean remove(ServerPlayer owner, String residentId) {
        boolean removed = unlocked(owner) && data(owner).removeRecord(owner.getUUID(), residentId);
        if (removed) ResidentHomes.get(owner.level().getServer()).remove(owner.getUUID(),residentId);
        return removed;
    }
    Settlement getOrCreate(UUID owner) {
        Settlement current = settlements.get(owner);
        if (current == null) {
            current = new Settlement(owner, DEFAULT_RESIDENT_CAPACITY, List.of());
            settlements.put(owner, current); setDirty();
        }
        return current;
    }
    Registration addRecord(UUID owner, SettlementResident resident) {
        Settlement current = getOrCreate(owner);
        if (current.residents().stream().anyMatch(r -> r.id().equals(resident.id()))) return Registration.DUPLICATE;
        if (current.residents().size() >= current.capacity()) return Registration.FULL;
        List<SettlementResident> residents = new ArrayList<>(current.residents());
        residents.add(resident);
        settlements.put(owner, new Settlement(owner, current.capacity(), residents)); setDirty();
        return Registration.ADDED;
    }
    boolean removeRecord(UUID owner, String id) {
        Settlement current = settlements.get(owner);
        if (current == null) return false;
        List<SettlementResident> residents = current.residents().stream().filter(r -> !r.id().equals(id)).toList();
        if (residents.size() == current.residents().size()) return false;
        settlements.put(owner, new Settlement(owner, current.capacity(), residents)); setDirty();
        return true;
    }
}
