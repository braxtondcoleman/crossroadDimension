package com.example.examplemod.guild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record GuildPlayerData(UUID playerId, List<String> completedOutposts, List<String> unlockedTechniques,
                              int miningProgress, int forestryProgress, Optional<ActiveCommission> activeCommission) {
    public static final Codec<GuildPlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("player").forGetter(GuildPlayerData::playerId),
            Codec.STRING.listOf().fieldOf("completed_outposts").forGetter(GuildPlayerData::completedOutposts),
            Codec.STRING.listOf().fieldOf("unlocked_techniques").forGetter(GuildPlayerData::unlockedTechniques),
            Codec.INT.optionalFieldOf("mining_progress", 0).forGetter(GuildPlayerData::miningProgress),
            Codec.INT.optionalFieldOf("forestry_progress", 0).forGetter(GuildPlayerData::forestryProgress),
            ActiveCommission.CODEC.optionalFieldOf("active_commission").forGetter(GuildPlayerData::activeCommission)
    ).apply(i, GuildPlayerData::new));

    public static GuildPlayerData empty(UUID id) { return new GuildPlayerData(id, List.of(), List.of(), 0, 0, Optional.empty()); }
    public int progress(GuildDiscipline d) { return d == GuildDiscipline.MINING ? miningProgress : forestryProgress; }
}
