package com.example.examplemod.guild;

import com.example.examplemod.CrossroadDimension;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class GuildOutpostSavedData extends SavedData {
    public static final Codec<GuildOutpostSavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("villages").forGetter(d -> List.copyOf(d.villages))
    ).apply(i, GuildOutpostSavedData::new));
    public static final SavedDataType<GuildOutpostSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "guild_outposts"), GuildOutpostSavedData::new, CODEC);
    private final Set<String> villages = new HashSet<>();
    public GuildOutpostSavedData() {}
    private GuildOutpostSavedData(List<String> entries) { villages.addAll(entries); }
    public boolean contains(String village) { return villages.contains(village); }
    public void add(String village) { villages.add(village); setDirty(); }
}
