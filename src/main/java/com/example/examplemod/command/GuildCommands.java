package com.example.examplemod.command;

import com.example.examplemod.guild.ActiveCommission;
import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import com.example.examplemod.guild.GuildPlayerData;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/** Operator commands for administering the executing player's Guild data. */
final class GuildCommands {
    private static final GuildManager GUILDS = new GuildManager();
    private static final List<String> DISCIPLINES = List.of("logging", "mining");
    private static final List<String> RANKS = List.of("recruit", "apprentice", "journeyman", "expert", "master");
    private static final List<String> TECHNIQUES = List.of("tree_feller", "woodsman", "canopy", "forests_grace",
            "vein_miner_i", "tunneller", "vein_miner_ii", "rift_breaker");

    private GuildCommands() {}

    static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("guild")
                .then(Commands.literal("info").executes(GuildCommands::info))
                .then(Commands.literal("reset")
                        .then(Commands.literal("all").executes(GuildCommands::resetAll))
                        .then(Commands.argument("discipline", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(DISCIPLINES, builder))
                                .executes(GuildCommands::resetDiscipline)))
                .then(Commands.literal("rank")
                        .then(Commands.argument("discipline", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(DISCIPLINES, builder))
                                .then(Commands.argument("rank", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(RANKS, builder))
                                        .executes(GuildCommands::rank))))
                .then(Commands.literal("unlock").then(techniqueArgument().executes(context -> setTechnique(context, true))))
                .then(Commands.literal("lock").then(techniqueArgument().executes(context -> setTechnique(context, false))))
                .then(Commands.literal("commission")
                        .then(Commands.literal("complete").executes(GuildCommands::completeCommission))
                        .then(Commands.literal("abandon").executes(GuildCommands::abandonCommission)))
                .then(Commands.literal("promote").executes(GuildCommands::promote))
                .then(Commands.literal("grant").then(Commands.literal("all").executes(GuildCommands::grantAll))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> techniqueArgument() {
        return Commands.argument("technique", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(TECHNIQUES, builder));
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GuildPlayerData data = GUILDS.playerData(context.getSource().getPlayerOrException());
        context.getSource().sendSuccess(() -> Component.literal("Crossroads Guild information"), false);
        context.getSource().sendSuccess(() -> Component.literal("Logging: " + rankName(data, GuildDiscipline.FORESTRY)
                + " (" + data.forestryProgress() + " XP, " + promotionProgress(data.forestryProgress()) + ")"), false);
        context.getSource().sendSuccess(() -> Component.literal("Mining: " + rankName(data, GuildDiscipline.MINING)
                + " (" + data.miningProgress() + " XP, " + promotionProgress(data.miningProgress()) + ")"), false);
        context.getSource().sendSuccess(() -> Component.literal("Commission: " + commission(data.activeCommission())), false);
        context.getSource().sendSuccess(() -> Component.literal("Permanent technique IDs: "
                + permanentTechniques(data)), false);
        context.getSource().sendSuccess(() -> Component.literal("Currently usable by rank: "
                + effectiveTechniques(data)), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int resetAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GUILDS.resetAll(context.getSource().getPlayerOrException());
        return success(context, "Reset all Guild progression.");
    }

    private static int resetDiscipline(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GuildDiscipline discipline = discipline(context);
        GUILDS.reset(context.getSource().getPlayerOrException(), discipline);
        return success(context, "Reset " + discipline.dataId() + " Guild progression.");
    }

    private static int rank(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GuildDiscipline discipline = discipline(context);
        String rank = StringArgumentType.getString(context, "rank").toLowerCase(Locale.ROOT);
        if (!RANKS.contains(rank)) return failure(context, "Unknown rank: " + rank);
        GUILDS.setRank(context.getSource().getPlayerOrException(), discipline, rankProgress(rank));
        return success(context, "Set " + discipline.dataId() + " rank to " + rank + ".");
    }

    private static int setTechnique(CommandContext<CommandSourceStack> context, boolean unlock) throws CommandSyntaxException {
        String technique = canonicalTechnique(StringArgumentType.getString(context, "technique").toLowerCase(Locale.ROOT));
        if (!TECHNIQUES.contains(technique)) return failure(context, "Unknown technique: " + technique);
        boolean changed = unlock ? GUILDS.unlockTechniqueForAdmin(context.getSource().getPlayerOrException(), technique)
                : GUILDS.lockTechnique(context.getSource().getPlayerOrException(), technique);
        if (!changed) return failure(context, "Technique was already " + (unlock ? "unlocked." : "locked."));
        return success(context, (unlock ? "Unlocked " : "Locked ") + technique + ".");
    }

    private static int completeCommission(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (!GUILDS.completeCommission(context.getSource().getPlayerOrException()))
            return failure(context, "There is no active commission.");
        return success(context, "Completed the active Guild commission.");
    }

    private static int abandonCommission(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (!GUILDS.abandonCommission(context.getSource().getPlayerOrException()))
            return failure(context, "There is no active commission.");
        return success(context, "Abandoned the active Guild commission.");
    }

    private static int promote(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GuildDiscipline discipline = GUILDS.promote(context.getSource().getPlayerOrException());
        return success(context, "Made " + discipline.dataId() + " eligible for its next promotion.");
    }

    private static int grantAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GUILDS.grantAll(context.getSource().getPlayerOrException());
        return success(context, "Granted all Guild ranks and techniques.");
    }

    private static GuildDiscipline discipline(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String value = StringArgumentType.getString(context, "discipline").toLowerCase(Locale.ROOT);
        if (!DISCIPLINES.contains(value)) throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().create();
        return GuildDiscipline.fromDataId(value);
    }

    private static int success(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendSuccess(() -> Component.literal(message), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int failure(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.literal(message));
        return 0;
    }

    private static int rankProgress(String rank) {
        return switch (rank) {
            case "apprentice" -> GuildManager.TRIAL_PROGRESS;
            case "journeyman" -> GuildManager.JOURNEYMAN_PROGRESS;
            case "expert" -> GuildManager.EXPERT_PROGRESS;
            case "master" -> GuildManager.MASTER_PROGRESS;
            default -> 0;
        };
    }

    private static String rankName(GuildPlayerData data, GuildDiscipline discipline) {
        int progress = data.progress(discipline);
        String legacyUnlock = discipline == GuildDiscipline.MINING ? "vein_miner" : "tree_capacitor";
        if (!data.unlockedTechniques().contains(legacyUnlock)) return "recruit";
        if (progress >= GuildManager.MASTER_PROGRESS) return "master";
        if (progress >= GuildManager.EXPERT_PROGRESS) return "expert";
        if (progress >= GuildManager.JOURNEYMAN_PROGRESS) return "journeyman";
        if (progress >= GuildManager.TRIAL_PROGRESS) return "apprentice";
        return "recruit";
    }

    private static String effectiveTechniques(GuildPlayerData data) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String technique : TECHNIQUES) if (data.unlockedTechniques().contains(technique)) result.add(technique);
        if (data.unlockedTechniques().contains("reforestation") && data.forestryProgress() >= GuildManager.MASTER_PROGRESS
                && !locked(data, "forests_grace")) result.add("forests_grace");
        if (data.unlockedTechniques().contains("tree_capacitor")) {
            if (data.forestryProgress() >= GuildManager.TRIAL_PROGRESS && !locked(data, "tree_feller")) result.add("tree_feller");
            if (data.forestryProgress() >= GuildManager.JOURNEYMAN_PROGRESS && !locked(data, "woodsman")) result.add("woodsman");
            if (data.forestryProgress() >= GuildManager.EXPERT_PROGRESS && !locked(data, "canopy")) result.add("canopy");
            if (data.forestryProgress() >= GuildManager.MASTER_PROGRESS && !locked(data, "forests_grace")) result.add("forests_grace");
        }
        if (data.unlockedTechniques().contains("vein_miner")) {
            if (data.miningProgress() >= GuildManager.TRIAL_PROGRESS && !locked(data, "vein_miner_i")) result.add("vein_miner_i");
            if (data.miningProgress() >= GuildManager.JOURNEYMAN_PROGRESS && !locked(data, "tunneller")) result.add("tunneller");
            if (data.miningProgress() >= GuildManager.EXPERT_PROGRESS && !locked(data, "vein_miner_ii")) result.add("vein_miner_ii");
            if (data.miningProgress() >= GuildManager.MASTER_PROGRESS && !locked(data, "rift_breaker")) result.add("rift_breaker");
        }
        return result.isEmpty() ? "none" : String.join(", ", result);
    }

    private static boolean locked(GuildPlayerData data, String technique) {
        return data.unlockedTechniques().contains("locked:" + technique);
    }

    private static String permanentTechniques(GuildPlayerData data) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String id : data.unlockedTechniques()) if (!id.startsWith("locked:")) result.add(canonicalTechnique(id));
        return result.isEmpty() ? "none" : String.join(", ", result);
    }

    private static String promotionProgress(int progress) {
        int target = progress < GuildManager.TRIAL_PROGRESS ? GuildManager.TRIAL_PROGRESS
                : progress < GuildManager.JOURNEYMAN_PROGRESS ? GuildManager.JOURNEYMAN_PROGRESS
                : progress < GuildManager.EXPERT_PROGRESS ? GuildManager.EXPERT_PROGRESS
                : GuildManager.MASTER_PROGRESS;
        return Math.min(progress, target) + "/" + target + " promotion progress";
    }

    private static String commission(Optional<ActiveCommission> commission) {
        return commission.map(active -> active.id() + " [" + active.discipline().dataId() + "] "
                + active.progress() + "/" + active.required() + (active.complete() ? " complete" : "")).orElse("none");
    }

    private static String canonicalTechnique(String id) {
        return switch (id) {
            case "tree_capacitor" -> "tree_feller";
            case "reforestation" -> "forests_grace";
            case "vein_miner", "vein_miner_1" -> "vein_miner_i";
            case "vein_miner_2" -> "vein_miner_ii";
            default -> id;
        };
    }
}
