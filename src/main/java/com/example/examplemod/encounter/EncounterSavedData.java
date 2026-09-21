package com.example.examplemod.encounter;

import com.example.examplemod.CrossroadDimension;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.*;

final class EncounterSavedData extends SavedData {
    static final Codec<EncounterSavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
            EncounterInstance.CODEC.listOf().optionalFieldOf("encounters", List.of()).forGetter(EncounterSavedData::all)
    ).apply(i, EncounterSavedData::new));
    private static final SavedDataType<EncounterSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "encounters"),
            () -> new EncounterSavedData(List.of()), CODEC);
    private static final Map<MinecraftServer, EncounterSavedData> LOADED = new WeakHashMap<>();
    static EncounterSavedData loaded(MinecraftServer server) { return LOADED.get(server); }
    private record BlockKey(String dimension, net.minecraft.core.BlockPos position) {}
    private final Map<BlockKey, UUID> byBlock = new HashMap<>();
    UUID blockOwner(String dimension, net.minecraft.core.BlockPos pos) { return byBlock.get(new BlockKey(dimension, pos)); }
    private final Map<UUID, EncounterInstance> encounters = new HashMap<>();
    private record ChunkKey(String dimension, int x, int z) {}
    private final Map<ChunkKey, Set<UUID>> byChunk = new HashMap<>();
    private final Map<UUID, UUID> byEntity = new HashMap<>();

    // Loading a save always requests safe recovery rather than resuming encounter gameplay.
    private EncounterSavedData(List<EncounterInstance> entries) {
        for (var entry : entries) encounters.put(entry.id(), entry.recover());
        reindex();
        if (!entries.isEmpty()) setDirty();
    }
    static EncounterSavedData get(MinecraftServer server) {
        if (!server.isSameThread()) throw new IllegalStateException("Encounter mutations require the server thread");
        var data = server.getDataStorage().computeIfAbsent(TYPE);
        LOADED.put(server, data);
        return data;
    }
    List<EncounterInstance> all() { return List.copyOf(encounters.values()); }
    EncounterInstance find(UUID id) { return encounters.get(id); }
    UUID entityOwner(UUID id) { return byEntity.get(id); }
    Set<UUID> inChunk(String dimension, int x, int z) {
        return Set.copyOf(byChunk.getOrDefault(new ChunkKey(dimension, x, z), Set.of()));
    }
    void put(EncounterInstance encounter) {
        encounters.put(encounter.id(), encounter);
        reindex();
        setDirty();
    }
    void remove(UUID id) {
        if (encounters.remove(id) != null) { reindex(); setDirty(); }
    }
    private void reindex() {
        byChunk.clear(); byEntity.clear(); byBlock.clear();
        for (var e : encounters.values()) {
            for (var b : e.blocks()) byChunk.computeIfAbsent(new ChunkKey(e.dimension(),
                    b.position().getX() >> 4, b.position().getZ() >> 4), key -> new HashSet<>()).add(e.id());
            for (var b : e.blocks()) if (b.ledgerOwned()) byBlock.put(new BlockKey(e.dimension(), b.position()), e.id());
            for (var id : e.entities()) byEntity.put(id, e.id());
        }
    }
}
