package com.example.examplemod.guild;

import com.example.examplemod.CrossroadDimension;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class GuildSavedData extends SavedData {
    public static final Codec<GuildSavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
            GuildPlayerData.CODEC.listOf().fieldOf("players").forGetter(GuildSavedData::values)
    ).apply(i, GuildSavedData::fromList));
    public static final SavedDataType<GuildSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "guild_players"), GuildSavedData::new, CODEC);
    private final Map<UUID, GuildPlayerData> players = new HashMap<>();

    private static GuildSavedData fromList(List<GuildPlayerData> list) {
        GuildSavedData data = new GuildSavedData();
        list.forEach(p -> data.players.put(p.playerId(), p));
        return data;
    }
    public GuildPlayerData get(UUID id) { return players.getOrDefault(id, GuildPlayerData.empty(id)); }
    public void put(GuildPlayerData data) { players.put(data.playerId(), data); setDirty(); }
    private List<GuildPlayerData> values() { return List.copyOf(players.values()); }
}
