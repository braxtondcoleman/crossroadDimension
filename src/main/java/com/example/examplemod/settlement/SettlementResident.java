package com.example.examplemod.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Data only. A stable registration ID is not an entity lookup or spawn instruction. */
public record SettlementResident(String id, String name, String service) {
    public static final Codec<SettlementResident> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(SettlementResident::id),
            Codec.STRING.fieldOf("name").forGetter(SettlementResident::name),
            Codec.STRING.optionalFieldOf("service", "").forGetter(SettlementResident::service)
    ).apply(i, SettlementResident::new));
    public SettlementResident {
        if (id.isBlank() || id.length() > 64 || name.isBlank() || name.length() > 64 || service.length() > 128)
            throw new IllegalArgumentException("Resident ID/name must be 1-64 characters; role/service at most 128.");
    }
}
