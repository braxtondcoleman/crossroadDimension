package com.example.examplemod.hearth;

import com.example.examplemod.CrossroadDimension;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** One player-owned Hearth flag, independent of Guild and realm saves. */
public final class HearthSavedData extends SavedData {
    public static final Codec<HearthSavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.xmap(UUID::fromString, UUID::toString).listOf()
                    .optionalFieldOf("settlement_foundation", List.of()).forGetter(HearthSavedData::players)
    ).apply(i, HearthSavedData::new));
    public static final SavedDataType<HearthSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "hearth_progression"),
            () -> new HearthSavedData(List.of()), CODEC);
    private final Set<UUID> foundations;

    private HearthSavedData(List<UUID> players) { foundations = new HashSet<>(players); }
    private List<UUID> players() { return List.copyOf(foundations); }
    public static HearthSavedData get(ServerPlayer player) {
        return player.level().getServer().getDataStorage().computeIfAbsent(TYPE);
    }
    public boolean foundationUnlocked(UUID player) { return foundations.contains(player); }
    public void unlockFoundation(UUID player) {
        if (foundations.add(player)) setDirty();
    }
}
