package com.example.examplemod.guild;

public enum GuildDiscipline {
    MINING("mining"), FORESTRY("logging");

    private final String dataId;

    GuildDiscipline(String dataId) { this.dataId = dataId; }
    public String dataId() { return dataId; }
    public static GuildDiscipline fromDataId(String id) {
        return "logging".equals(id) || "forestry".equals(id) ? FORESTRY : MINING;
    }
}
