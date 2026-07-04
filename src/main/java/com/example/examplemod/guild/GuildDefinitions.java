package com.example.examplemod.guild;

import com.example.examplemod.CrossroadDimension;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class GuildDefinitions {
    public record CommissionDefinition(String id, String event, String target, int amount, int guildProgress, int weight) {}
    private static final EnumMap<GuildDiscipline, List<CommissionDefinition>> COMMISSIONS = new EnumMap<>(GuildDiscipline.class);
    private static final EnumMap<GuildDiscipline, CommissionDefinition> TRIALS = new EnumMap<>(GuildDiscipline.class);

    private GuildDefinitions() {}
    public static void load() {
        try (InputStream stream = GuildDefinitions.class.getResourceAsStream("/assets/crossroaddimension/guild/professions.json")) {
            if (stream == null) throw new FileNotFoundException("professions.json");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject professions = root.getAsJsonObject("professions");
            for (GuildDiscipline discipline : GuildDiscipline.values()) {
                JsonObject profession = professions.getAsJsonObject(discipline.dataId());
                List<CommissionDefinition> definitions = new ArrayList<>();
                for (JsonElement element : profession.getAsJsonArray("contracts")) {
                    JsonObject c = element.getAsJsonObject();
                    String event = c.get("event").getAsString();
                    // Never offer an objective until its event adapter exists: commissions cannot be abandoned.
                    if (!event.equals("break_block") && !event.equals("craft_item")) continue;
                    definitions.add(new CommissionDefinition(c.get("id").getAsString(), c.get("event").getAsString(),
                            c.get("target").getAsString(), c.get("amount").getAsInt(), c.get("guildProgress").getAsInt(), c.get("weight").getAsInt()));
                }
                COMMISSIONS.put(discipline, List.copyOf(definitions));
                JsonObject trial = profession.getAsJsonObject("promotionContracts").getAsJsonObject("apprentice");
                TRIALS.put(discipline, new CommissionDefinition("trial_" + discipline.dataId(), trial.get("event").getAsString(),
                        trial.get("target").getAsString(), trial.get("amount").getAsInt(), 0, 1));
            }
            CrossroadDimension.LOGGER.info("Loaded {} Guild commission definitions", COMMISSIONS.values().stream().mapToInt(List::size).sum());
        } catch (Exception e) {
            CrossroadDimension.LOGGER.error("Unable to load Guild definitions", e);
            COMMISSIONS.clear();
        }
    }
    public static List<CommissionDefinition> commissions(GuildDiscipline d) { return COMMISSIONS.getOrDefault(d, List.of()); }
    public static CommissionDefinition trial(GuildDiscipline d) { return TRIALS.get(d); }
}
