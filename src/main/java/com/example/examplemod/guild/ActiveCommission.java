package com.example.examplemod.guild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record ActiveCommission(String id, GuildDiscipline discipline, String event, String target,
                               int required, int progress, int guildProgress, boolean trial, String sourceOutpost) {
    public static final Codec<ActiveCommission> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(ActiveCommission::id),
            Codec.STRING.xmap(GuildDiscipline::fromDataId, GuildDiscipline::dataId).fieldOf("discipline").forGetter(ActiveCommission::discipline),
            Codec.STRING.fieldOf("event").forGetter(ActiveCommission::event),
            Codec.STRING.fieldOf("target").forGetter(ActiveCommission::target),
            Codec.INT.fieldOf("required").forGetter(ActiveCommission::required),
            Codec.INT.fieldOf("progress").forGetter(ActiveCommission::progress),
            Codec.INT.fieldOf("guild_progress").forGetter(ActiveCommission::guildProgress),
            Codec.BOOL.optionalFieldOf("trial", false).forGetter(ActiveCommission::trial),
            Codec.STRING.optionalFieldOf("source_outpost", "").forGetter(ActiveCommission::sourceOutpost)
    ).apply(i, ActiveCommission::new));

    public ActiveCommission advance(int amount) {
        return new ActiveCommission(id, discipline, event, target, required, Math.min(required, progress + amount), guildProgress, trial, sourceOutpost);
    }
    public boolean complete() { return progress >= required; }
}
