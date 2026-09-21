package com.example.examplemod.command;

import com.example.examplemod.hearth.HearthSavedData;
import com.example.examplemod.settlement.SettlementResident;
import com.example.examplemod.settlement.SettlementSavedData;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.StringReader;
import java.util.List;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** Operator-only, executing player's data-only test records. No entity creation. */
final class SettlementCommands {
    private SettlementCommands() {}
    static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("settlement")
                .then(Commands.literal("add").then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("name", StringArgumentType.string())
                                .executes(c -> add(c, ""))
                                .then(Commands.argument("service", StringArgumentType.greedyString())
                                        .executes(c -> add(c, StringArgumentType.getString(c, "service")))))))
                .then(Commands.literal("remove").then(Commands.argument("id", StringArgumentType.greedyString())
                        .suggests((c, builder) -> {
                            var player = c.getSource().getPlayerOrException();
                            if (HearthSavedData.get(player).foundationUnlocked(player.getUUID())) {
                                for (var resident : SettlementSavedData.snapshot(player).residents())
                                    if (resident.id().startsWith(builder.getRemaining())) builder.suggest(resident.id());
                            }
                            return builder.buildFuture();
                        })
                        .executes(c -> {
                            var player = c.getSource().getPlayerOrException();
                            if (!HearthSavedData.get(player).foundationUnlocked(player.getUUID()))
                                return result(c, false, "Settlement Foundation is locked. Unlock it before removing residents.");
                            String input = StringArgumentType.getString(c, "id");
                            String id = resolveResidentId(SettlementSavedData.snapshot(player).residents(), input);
                            if (id == null) return result(c, false, "No registered resident matches [" + input + "]. Use Tab to choose an ID from your Settlement.");
                            boolean removed = SettlementSavedData.remove(player, id);
                            return result(c, removed, removed ? "Resident record removed: " + id + ". Reopen Hearth to refresh."
                                    : "That resident is no longer in your Settlement. Run /crossroads settlement list again.");
                        })))
                .then(Commands.literal("tier").then(Commands.argument("tier", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1,100))
                        .then(Commands.argument("id", StringArgumentType.greedyString()).suggests((c,b) -> {
                            for(var resident:SettlementSavedData.snapshot(c.getSource().getPlayerOrException()).residents())
                                if(resident.id().startsWith(b.getRemaining()))b.suggest(resident.id());
                            return b.buildFuture();
                        }).executes(c -> {
                            var player=c.getSource().getPlayerOrException();
                            var id=resolveResidentId(SettlementSavedData.snapshot(player).residents(),StringArgumentType.getString(c,"id"));
                            int tier=com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c,"tier");
                            boolean changed=id!=null && com.example.examplemod.settlement.PartnerService.setTier(player,id,tier);
                            return result(c,changed,changed?"Partner Tier set to " + tier + ".":"No partner home record found, or Settlement Foundation is locked.");
                        }))))
                .then(Commands.literal("list").executes(c -> {
                    var player = c.getSource().getPlayerOrException();
                    if (!HearthSavedData.get(player).foundationUnlocked(player.getUUID())) return result(c, false, "Unlock Settlement Foundation first.");
                    var settlement = SettlementSavedData.snapshot(player);
                    result(c, true, "Residents: " + settlement.residents().size() + "/" + settlement.capacity());
                    for (var r : settlement.residents()) result(c, true, r.id() + " - " + r.name() + (r.service().isBlank() ? "" : " - " + r.service()));
                    return 1;
                })));
    }
    /** Resolve against the same roster that list displays; always return the stored ID unchanged. */
    static String resolveResidentId(List<SettlementResident> residents, String input) {
        for (var resident : residents) if (resident.id().equals(input)) return resident.id();
        String candidate = input.strip();
        // greedyString deliberately retains quotes; support a quoted full ID pasted from chat as well.
        if (!candidate.isEmpty() && StringReader.isQuotedStringStart(candidate.charAt(0))) {
            try {
                var reader = new StringReader(candidate);
                String unquoted = reader.readString();
                if (!reader.canRead()) candidate = unquoted;
            } catch (CommandSyntaxException ignored) { return null; }
        }
        for (var resident : residents) if (resident.id().equals(candidate)) return resident.id();
        // Compatibility only after exact lookup, so unprefixed stored IDs also round-trip correctly.
        if (!candidate.contains(":")) {
            for (var resident : residents) if (resident.id().equals("debug:" + candidate)) return resident.id();
        }
        return null;
    }
    private static int add(CommandContext<CommandSourceStack> c, String service) throws CommandSyntaxException {
        var player = c.getSource().getPlayerOrException();
        try {
            var resident = new SettlementResident("debug:" + StringArgumentType.getString(c, "id"), StringArgumentType.getString(c, "name"), service);
            var outcome = SettlementSavedData.register(player, resident);
            return result(c, outcome == SettlementSavedData.Registration.ADDED, switch (outcome) {
                case ADDED -> "Test resident added (data only). Reopen Hearth to refresh.";
                case FOUNDATION_LOCKED -> "Unlock Settlement Foundation first.";
                case FULL -> "Resident capacity reached.";
                case DUPLICATE -> "That test resident ID is already registered.";
            });
        } catch (IllegalArgumentException e) { return result(c, false, e.getMessage()); }
    }
    private static int result(CommandContext<CommandSourceStack> c, boolean success, String message) {
        if (success) c.getSource().sendSuccess(() -> Component.literal(message), false);
        else c.getSource().sendFailure(Component.literal(message));
        return success ? 1 : 0;
    }
}
